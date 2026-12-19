import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'package:intl/intl.dart';

import '../../../shared/theme/app_theme.dart';
import '../../requests/presentation/new_request_screen.dart';
import '../data/customer_home_repository.dart';
import 'contract_detail_screen.dart';
import 'quotation_request_screen.dart';
import 'repair_detail_screen.dart';
import 'service_history_screen.dart';

final _myRepairsProvider = FutureProvider.autoDispose(
    (ref) => ref.watch(customerHomeRepositoryProvider).myRepairs());

final _portalProvider = FutureProvider.autoDispose(
    (ref) => ref.watch(customerHomeRepositoryProvider).portal());

final _myContractsProvider = FutureProvider.autoDispose(
    (ref) => ref.watch(customerHomeRepositoryProvider).myContracts());

class CustomerHomeScreen extends ConsumerWidget {
  const CustomerHomeScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final repairsAsync = ref.watch(_myRepairsProvider);
    final contractsAsync = ref.watch(_myContractsProvider);
    final portal = ref.watch(_portalProvider).asData?.value;
    final allowRequests = portal?.serviceRequests ?? true;
    final allowQuotes = portal?.quotations ?? false;
    final allowHistory = portal?.serviceHistory ?? false;

    return Scaffold(
      body: RefreshIndicator(
        onRefresh: () {
          final contracts = ref.refresh(_myContractsProvider.future);
          final repairs = ref.refresh(_myRepairsProvider.future);
          final portalFuture = ref.refresh(_portalProvider.future);
          return Future.wait([contracts, repairs, portalFuture]);
        },
        child: repairsAsync.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) => ListView(
            children: [
              const SizedBox(height: 120),
              Center(
                child: Column(
                  children: [
                    const Icon(Icons.error_outline,
                        size: 48, color: AppTheme.error),
                    const SizedBox(height: AppTheme.spaceM),
                    Text(e.toString(),
                        style: const TextStyle(color: AppTheme.error),
                        textAlign: TextAlign.center),
                    const SizedBox(height: AppTheme.spaceM),
                    FilledButton(
                        onPressed: () => ref.invalidate(_myRepairsProvider),
                        child: const Text('Retry')),
                  ],
                ),
              ),
            ],
          ),
          data: (items) {
            final contracts = _contractHeader(context, contractsAsync);
            return ListView(
              padding: const EdgeInsets.all(AppTheme.spaceM),
              children: [
                if (allowHistory) ...[
                  Card(
                    margin: EdgeInsets.zero,
                    child: ListTile(
                      leading: const Icon(Icons.history, color: AppTheme.primary),
                      title: const Text('Service history'),
                      subtitle: const Text('Completed visits for your account'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () => Navigator.of(context).push(
                        MaterialPageRoute(
                            builder: (_) => const ServiceHistoryScreen()),
                      ),
                    ),
                  ),
                  const SizedBox(height: AppTheme.spaceM),
                ],
                if (allowQuotes) ...[
                  Card(
                    margin: EdgeInsets.zero,
                    child: ListTile(
                      leading: const Icon(Icons.request_quote_outlined,
                          color: AppTheme.primary),
                      title: const Text('Request quotation'),
                      subtitle: const Text('Ask this shop for a price'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () => Navigator.of(context).push(
                        MaterialPageRoute(
                            builder: (_) => const QuotationRequestScreen()),
                      ),
                    ),
                  ),
                  const SizedBox(height: AppTheme.spaceM),
                ],
                if (contracts != null) ...[
                  contracts,
                  const SizedBox(height: AppTheme.spaceM),
                ],
                if (items.isEmpty)
                  Padding(
                    padding: const EdgeInsets.only(top: 48),
                    child: Column(
                      children: [
                        const Icon(Icons.build_circle_outlined,
                            size: 80, color: AppTheme.textSecondary),
                        const SizedBox(height: AppTheme.spaceM),
                        const Text('No repairs yet'),
                        if (allowRequests) ...[
                          const SizedBox(height: AppTheme.spaceXS),
                          const Text(
                            'Tap the button below to submit\nyour first repair request.',
                            style: TextStyle(color: AppTheme.textSecondary),
                            textAlign: TextAlign.center,
                          ),
                        ],
                      ],
                    ),
                  )
                else
                  for (var i = 0; i < items.length; i++) ...[
                    if (i > 0) const SizedBox(height: AppTheme.spaceS),
                    _RepairCard(
                      item: items[i],
                      onTap: () => Navigator.of(context).push(
                        MaterialPageRoute(
                            builder: (_) => RepairDetailScreen(
                                referenceNumber: items[i].referenceNumber)),
                      ),
                    ),
                  ],
              ],
            );
          },
        ),
      ),
      floatingActionButton: allowRequests
          ? FloatingActionButton.extended(
              onPressed: () async {
                final submitted = await Navigator.of(context).push<bool>(
                  MaterialPageRoute(builder: (_) => const NewRequestScreen()),
                );
                if (submitted == true) ref.invalidate(_myRepairsProvider);
              },
              icon: const Icon(Icons.add),
              label: const Text('New Request'),
            )
          : null,
    );
  }

  Widget? _contractHeader(
      BuildContext context, AsyncValue<CustomerContracts> contractsAsync) {
    return contractsAsync.maybeWhen(
      data: (page) {
        if (!page.enabled || page.contracts.isEmpty) return null;
        final expiring = page.contracts
            .where((contract) => contract.stage == 'EXPIRING')
            .toList()
          ..sort((a, b) => a.endsOn.compareTo(b.endsOn));
        return Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            if (expiring.isNotEmpty) _RenewalBanner(contract: expiring.first),
            for (final contract in page.contracts) ...[
              const SizedBox(height: AppTheme.spaceS),
              _ContractCard(contract: contract),
            ],
          ],
        );
      },
      orElse: () => null,
    );
  }

}

class _RenewalBanner extends StatelessWidget {
  const _RenewalBanner({required this.contract});
  final CustomerContract contract;

  @override
  Widget build(BuildContext context) {
    final ends = DateTime.tryParse(contract.endsOn);
    final when = ends == null
        ? contract.endsOn
        : DateFormat('d MMM yyyy').format(ends);
    return Card(
      color: const Color(0xFFFFF4E5),
      child: InkWell(
        onTap: () => Navigator.of(context).push(MaterialPageRoute(
          builder: (_) => ContractDetailScreen(contractId: contract.id),
        )),
        child: Padding(
          padding: const EdgeInsets.all(AppTheme.spaceM),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Your annual maintenance ends on $when. Apply for renewal.'),
              const SizedBox(height: AppTheme.spaceS),
              const Text('Apply for renewal',
                  style: TextStyle(
                      color: Color(0xFF6B3A00), fontWeight: FontWeight.w600)),
            ],
          ),
        ),
      ),
    );
  }
}

class _ContractCard extends StatelessWidget {
  const _ContractCard({required this.contract});
  final CustomerContract contract;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: EdgeInsets.zero,
      child: InkWell(
        onTap: () => Navigator.of(context).push(MaterialPageRoute(
          builder: (_) => ContractDetailScreen(contractId: contract.id),
        )),
        child: Padding(
          padding: const EdgeInsets.all(AppTheme.spaceM),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(contract.referenceNumber,
                  style: const TextStyle(
                      color: AppTheme.primary, fontWeight: FontWeight.bold)),
              const SizedBox(height: AppTheme.spaceXS),
              Text(contract.equipment),
              const SizedBox(height: AppTheme.spaceXS),
              Text(contract.stageLabel,
                  style: const TextStyle(color: AppTheme.textSecondary)),
            ],
          ),
        ),
      ),
    );
  }
}

class _RepairCard extends StatelessWidget {
  const _RepairCard({required this.item, this.onTap});
  final RepairListItem item;
  final VoidCallback? onTap;

  static const _statusColors = {
    'Submitted — Under Review': AppTheme.warning,
    'More Information Needed': AppTheme.secondary,
    'Accepted — Being Prepared': AppTheme.primary,
    'Assigned to Technician': AppTheme.primary,
    'Appointment Scheduled': AppTheme.primary,
    'Repair In Progress': AppTheme.success,
    'Waiting for Parts': AppTheme.warning,
    'Repair Completed': AppTheme.success,
    'Not Accepted': AppTheme.error,
    'Cancelled': AppTheme.textSecondary,
  };

  Color get _statusColor =>
      _statusColors[item.friendlyStatus] ?? AppTheme.textSecondary;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: EdgeInsets.zero,
      child: InkWell(
        borderRadius: BorderRadius.circular(AppTheme.radiusM),
        onTap: onTap,
        child: Padding(
        padding: const EdgeInsets.all(AppTheme.spaceM),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    item.referenceNumber,
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(
                          color: AppTheme.primary,
                          fontWeight: FontWeight.bold,
                        ),
                  ),
                ),
                const Icon(Icons.chevron_right, color: AppTheme.textSecondary),
              ],
            ),
            const SizedBox(height: AppTheme.spaceXS),
            Text(item.deviceCategoryName,
                style: Theme.of(context).textTheme.bodyMedium),
            if (item.showStatus) ...[
              const SizedBox(height: AppTheme.spaceS),
              Container(
              padding:
                  const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                color: _statusColor.withValues(alpha: 0.10),
                borderRadius: BorderRadius.circular(12),
                border: Border.all(
                    color: _statusColor.withValues(alpha: 0.35)),
              ),
              child: Text(
                item.friendlyStatus,
                style: TextStyle(
                  fontSize: 12,
                  color: _statusColor,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
            ],
          ],
        ),
      ),
      ),
    );
  }
}
