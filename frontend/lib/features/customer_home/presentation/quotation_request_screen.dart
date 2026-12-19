import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../shared/theme/app_theme.dart';
import '../data/customer_home_repository.dart';

class QuotationRequestScreen extends ConsumerStatefulWidget {
  const QuotationRequestScreen({super.key});

  @override
  ConsumerState<QuotationRequestScreen> createState() =>
      _QuotationRequestScreenState();
}

class _QuotationRequestScreenState extends ConsumerState<QuotationRequestScreen> {
  List<QuotationDeviceType> _types = const [];
  String? _deviceTypeId;
  final _details = TextEditingController();
  var _loading = true;
  var _sending = false;
  String? _error;
  String? _confirmation;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void dispose() {
    _details.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final types =
          await ref.read(customerHomeRepositoryProvider).quotationDeviceTypes();
      if (!mounted) return;
      setState(() {
        _types = types;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = e.toString();
      });
    }
  }

  Future<void> _submit() async {
    final typeId = _deviceTypeId;
    if (typeId == null || _sending) return;
    setState(() {
      _sending = true;
      _error = null;
    });
    try {
      final saved = await ref
          .read(customerHomeRepositoryProvider)
          .submitQuotation(typeId, _details.text);
      if (!mounted) return;
      setState(() {
        _sending = false;
        _confirmation = saved.message;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _sending = false;
        _error = e.toString();
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Request quotation')),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _confirmation != null
              ? Padding(
                  padding: const EdgeInsets.all(AppTheme.spaceL),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(Icons.check_circle_outline,
                          color: AppTheme.success, size: 48),
                      const SizedBox(height: AppTheme.spaceM),
                      Text(_confirmation!),
                    ],
                  ),
                )
              : ListView(
                  padding: const EdgeInsets.all(AppTheme.spaceM),
                  children: [
                    if (_types.isEmpty)
                      const Text(
                        'This shop has not added quotation device types yet. Please contact the shop.',
                      )
                    else ...[
                      DropdownButtonFormField<String>(
                        isExpanded: true,
                        value: _deviceTypeId, // ignore: deprecated_member_use
                        decoration: const InputDecoration(labelText: 'Device type'),
                        items: [
                          for (final type in _types)
                            DropdownMenuItem(value: type.id, child: Text(type.name)),
                        ],
                        onChanged: _sending
                            ? null
                            : (value) => setState(() => _deviceTypeId = value),
                      ),
                      const SizedBox(height: AppTheme.spaceM),
                      TextField(
                        controller: _details,
                        minLines: 4,
                        maxLines: 8,
                        enabled: !_sending,
                        decoration: const InputDecoration(
                          labelText: 'Additional details',
                          alignLabelWithHint: true,
                          hintText:
                              'Describe your requirements, device specifications or any additional information...',
                        ),
                      ),
                    ],
                    if (_error != null) ...[
                      const SizedBox(height: AppTheme.spaceM),
                      Text(_error!, style: const TextStyle(color: AppTheme.error)),
                    ],
                    const SizedBox(height: AppTheme.spaceL),
                    FilledButton(
                      onPressed: _types.isEmpty || _deviceTypeId == null || _sending
                          ? null
                          : _submit,
                      child: Text(_sending
                          ? 'Submitting...'
                          : 'Submit Quotation Request'),
                    ),
                  ],
                ),
    );
  }
}
