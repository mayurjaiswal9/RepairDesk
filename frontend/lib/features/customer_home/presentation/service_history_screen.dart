import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../../../shared/theme/app_theme.dart';
import '../../attachments/presentation/attachments_widget.dart';
import '../data/customer_home_repository.dart';

class ServiceHistoryScreen extends ConsumerStatefulWidget {
  const ServiceHistoryScreen({super.key});

  @override
  ConsumerState<ServiceHistoryScreen> createState() => _ServiceHistoryScreenState();
}

class _ServiceHistoryScreenState extends ConsumerState<ServiceHistoryScreen> {
  final List<ServiceHistoryItem> _items = [];
  var _page = 0;
  var _hasNext = false;
  var _loading = true;
  var _loadingMore = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load(reset: true);
  }

  Future<void> _load({required bool reset}) async {
    final nextPage = reset ? 0 : _page + 1;
    setState(() {
      if (reset) {
        _loading = true;
        _error = null;
      } else {
        _loadingMore = true;
      }
    });
    try {
      final page = await ref.read(customerHomeRepositoryProvider).serviceHistory(page: nextPage);
      if (!mounted) return;
      setState(() {
        if (reset) _items.clear();
        _items.addAll(page.items);
        _page = nextPage;
        _hasNext = page.hasNext;
        _loading = false;
        _loadingMore = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _loadingMore = false;
        _error = e.toString();
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Service history')),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null && _items.isEmpty
              ? Center(
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Text(_error!, style: const TextStyle(color: AppTheme.error), textAlign: TextAlign.center),
                      const SizedBox(height: AppTheme.spaceM),
                      FilledButton(onPressed: () => _load(reset: true), child: const Text('Retry')),
                    ],
                  ),
                )
              : RefreshIndicator(
                  onRefresh: () => _load(reset: true),
                  child: _items.isEmpty
                      ? ListView(
                          children: const [
                            SizedBox(height: 80),
                            Icon(Icons.history, size: 64, color: AppTheme.textSecondary),
                            SizedBox(height: AppTheme.spaceM),
                            Center(child: Text('No completed visits yet', style: TextStyle(fontWeight: FontWeight.w700))),
                            SizedBox(height: AppTheme.spaceS),
                            Padding(
                              padding: EdgeInsets.symmetric(horizontal: 32),
                              child: Text(
                                'When this shop finishes a repair for you, it will be listed here.',
                                textAlign: TextAlign.center,
                                style: TextStyle(color: AppTheme.textSecondary),
                              ),
                            ),
                          ],
                        )
                      : ListView.separated(
                          padding: const EdgeInsets.all(AppTheme.spaceM),
                          itemCount: _items.length + (_hasNext ? 1 : 0),
                          separatorBuilder: (_, _) => const SizedBox(height: AppTheme.spaceS),
                          itemBuilder: (context, index) {
                            if (index >= _items.length) {
                              return Center(
                                child: _loadingMore
                                    ? const Padding(
                                        padding: EdgeInsets.all(12),
                                        child: CircularProgressIndicator(),
                                      )
                                    : TextButton(
                                        onPressed: () => _load(reset: false),
                                        child: const Text('Load more'),
                                      ),
                              );
                            }
                            final item = _items[index];
                            return Card(
                              margin: EdgeInsets.zero,
                              child: ListTile(
                                title: Text(item.referenceNumber,
                                    style: const TextStyle(color: AppTheme.primary, fontWeight: FontWeight.w700)),
                                subtitle: Text(_subtitle(item)),
                                trailing: const Icon(Icons.chevron_right),
                                onTap: () => Navigator.of(context).push(MaterialPageRoute(
                                  builder: (_) => ServiceHistoryDetailScreen(referenceNumber: item.referenceNumber),
                                )),
                              ),
                            );
                          },
                        ),
                ),
    );
  }

  String _subtitle(ServiceHistoryItem item) {
    final parts = <String>[
      item.deviceType,
      if (_formatDate(item.completedAt) != null) _formatDate(item.completedAt)!,
      if (item.summary.isNotEmpty) item.summary,
      if ((item.technicianName ?? '').trim().isNotEmpty) 'Technician: ${item.technicianName}',
      item.status,
    ];
    return parts.join('\n');
  }
}

class ServiceHistoryDetailScreen extends ConsumerWidget {
  const ServiceHistoryDetailScreen({super.key, required this.referenceNumber});
  final String referenceNumber;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final detail = ref.watch(_detailFamily(referenceNumber));
    return Scaffold(
      appBar: AppBar(title: Text(referenceNumber)),
      body: detail.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Text(e.toString(), style: const TextStyle(color: AppTheme.error), textAlign: TextAlign.center),
              FilledButton(
                onPressed: () => ref.invalidate(_detailFamily(referenceNumber)),
                child: const Text('Retry'),
              ),
            ],
          ),
        ),
        data: (visit) {
          final model = [visit.deviceBrand, visit.deviceModel].whereType<String>().where((v) => v.trim().isNotEmpty).join(' · ');
          return ListView(
            padding: const EdgeInsets.all(AppTheme.spaceM),
            children: [
              Text(visit.deviceType, style: Theme.of(context).textTheme.titleMedium),
              if (model.isNotEmpty) Text(model, style: const TextStyle(color: AppTheme.textSecondary)),
              const SizedBox(height: AppTheme.spaceM),
              _Line(label: 'Reported issue', value: visit.issueDescription),
              _Line(label: 'Service date', value: _formatDate(visit.completedAt) ?? 'Date unavailable'),
              if ((visit.technicianName ?? '').trim().isNotEmpty)
                _Line(label: 'Technician', value: visit.technicianName),
              _Line(label: 'Work performed', value: visit.resolutionSummary),
              if (visit.requestId != null) ...[
                const SizedBox(height: AppTheme.spaceM),
                const Text('Your photos', style: TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: AppTheme.spaceS),
                AttachmentsWidget(
                  ownerType: 'REPAIR_REQUEST',
                  ownerId: visit.requestId!,
                  canUpload: false,
                  canDelete: false,
                  showHeader: false,
                ),
              ],
            ],
          );
        },
      ),
    );
  }
}

final _detailFamily = FutureProvider.autoDispose.family<ServiceHistoryDetail, String>(
  (ref, reference) => ref.watch(customerHomeRepositoryProvider).serviceHistoryDetail(reference),
);

class _Line extends StatelessWidget {
  const _Line({required this.label, required this.value});
  final String label;
  final String? value;

  @override
  Widget build(BuildContext context) {
    final text = (value ?? '').trim();
    if (text.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(label, style: const TextStyle(fontSize: 12, color: AppTheme.textSecondary)),
          const SizedBox(height: 2),
          Text(text),
        ],
      ),
    );
  }
}

String? _formatDate(String? raw) {
  if (raw == null || raw.isEmpty) return null;
  final parsed = DateTime.tryParse(raw);
  if (parsed == null) return null;
  return DateFormat('d MMM yyyy').format(parsed.toLocal());
}
