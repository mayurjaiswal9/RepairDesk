import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../shared/theme/app_theme.dart';
import '../data/alert_preferences_repository.dart';

class AlertPreferencesScreen extends ConsumerStatefulWidget {
  const AlertPreferencesScreen({super.key});

  @override
  ConsumerState<AlertPreferencesScreen> createState() => _AlertPreferencesScreenState();
}

class _AlertPreferencesScreenState extends ConsumerState<AlertPreferencesScreen> {
  AlertPreferences? _prefs;
  Object? _error;
  bool _loading = true;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final prefs = await ref.read(alertPreferencesRepositoryProvider).load();
      if (!mounted) return;
      setState(() {
        _prefs = prefs;
        _loading = false;
      });
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _error = error;
        _loading = false;
      });
    }
  }

  Future<void> _save() async {
    final prefs = _prefs;
    if (prefs == null || _saving) return;
    setState(() => _saving = true);
    try {
      final saved = await ref.read(alertPreferencesRepositoryProvider).save(prefs.categories);
      if (!mounted) return;
      setState(() {
        _prefs = saved;
        _saving = false;
      });
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Alert choices saved')),
      );
    } catch (error) {
      if (!mounted) return;
      setState(() => _saving = false);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Could not save alert choices')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('My alerts')),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Icon(Icons.error_outline, size: 48, color: AppTheme.error),
                      const SizedBox(height: AppTheme.spaceM),
                      const Text('Could not load alert choices'),
                      const SizedBox(height: AppTheme.spaceM),
                      FilledButton(onPressed: _load, child: const Text('Retry')),
                    ],
                  ),
                )
              : ListView(
                  padding: const EdgeInsets.all(AppTheme.spaceM),
                  children: [
                    const Text(
                      'Phone popups and text messages stay off until you switch them on. This is only for your account. The inbox is unchanged.',
                    ),
                    const SizedBox(height: AppTheme.spaceS),
                    Text(
                      _prefs?.smsAvailable == true
                          ? 'Text messages are sent to your mobile number.'
                          : 'Text message choices are saved. Texts are not sent until a provider is connected.',
                      style: const TextStyle(color: AppTheme.textSecondary),
                    ),
                    const SizedBox(height: AppTheme.spaceM),
                    for (final category in _prefs?.categories ?? const <AlertCategoryPreference>[])
                      _CategoryCard(
                        category: category,
                        enabled: !_saving,
                        onChanged: () => setState(() {}),
                      ),
                    const SizedBox(height: AppTheme.spaceM),
                    FilledButton(
                      onPressed: _saving ? null : _save,
                      child: Text(_saving ? 'Saving…' : 'Save'),
                    ),
                  ],
                ),
    );
  }
}

class _CategoryCard extends StatelessWidget {
  const _CategoryCard({
    required this.category,
    required this.enabled,
    required this.onChanged,
  });

  final AlertCategoryPreference category;
  final bool enabled;
  final VoidCallback onChanged;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: AppTheme.spaceM),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(category.label, style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 4),
            Text(category.description, style: const TextStyle(color: AppTheme.textSecondary)),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('Mobile app popup'),
              value: category.mobilePush,
              onChanged: enabled
                  ? (value) {
                      category.mobilePush = value;
                      onChanged();
                    }
                  : null,
            ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('SMS'),
              value: category.sms,
              onChanged: enabled
                  ? (value) {
                      category.sms = value;
                      onChanged();
                    }
                  : null,
            ),
          ],
        ),
      ),
    );
  }
}
