import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../../../core/error/app_exception.dart';
import '../../../shared/theme/app_theme.dart';
import '../data/customer_home_repository.dart';

final _contractFamily = FutureProvider.autoDispose
    .family<CustomerContract, String>((ref, id) =>
        ref.watch(customerHomeRepositoryProvider).contract(id));

class ContractDetailScreen extends ConsumerStatefulWidget {
  const ContractDetailScreen({super.key, required this.contractId});
  final String contractId;

  @override
  ConsumerState<ContractDetailScreen> createState() =>
      _ContractDetailScreenState();
}

class _ContractDetailScreenState extends ConsumerState<ContractDetailScreen> {
  final _note = TextEditingController();
  bool _busy = false;
  String? _error;

  @override
  void dispose() {
    _note.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final detail = ref.watch(_contractFamily(widget.contractId));
    return Scaffold(
      appBar: AppBar(title: const Text('Annual maintenance')),
      body: detail.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text(_message(e))),
        data: (contract) => ListView(
          padding: const EdgeInsets.all(AppTheme.spaceM),
          children: [
            Text(contract.referenceNumber,
                style: Theme.of(context).textTheme.titleLarge?.copyWith(
                    color: AppTheme.primary, fontWeight: FontWeight.bold)),
            const SizedBox(height: AppTheme.spaceS),
            Text(contract.stageLabel,
                style: const TextStyle(color: AppTheme.textSecondary)),
            const SizedBox(height: AppTheme.spaceM),
            Text(contract.equipment),
            const SizedBox(height: AppTheme.spaceS),
            Text(contract.site,
                style: const TextStyle(color: AppTheme.textSecondary)),
            const SizedBox(height: AppTheme.spaceM),
            _row('Starts', _date(contract.startsOn)),
            _row('Ends', _date(contract.endsOn)),
            _row('Visits',
                '${contract.visitsUsed} of ${contract.visitsIncluded}'),
            _row('Labour',
                contract.labourCovered ? 'Covered' : 'Quoted separately'),
            _row('Parts',
                contract.partsCovered ? 'Covered' : 'Quoted separately'),
            if (contract.renewalNote != null &&
                contract.renewalNote!.isNotEmpty) ...[
              const SizedBox(height: AppTheme.spaceM),
              Text(contract.renewalNote!),
            ],
            const SizedBox(height: AppTheme.spaceL),
            if (contract.stage == 'EXPIRING')
              FilledButton(
                onPressed: _busy ? null : () => _renew(),
                child: Text(_busy ? 'Sending…' : 'Apply for renewal'),
              ),
            if (contract.stage == 'RENEWAL_REQUESTED')
              const Text(
                  'Renewal requested. Ace Telecom will send the price. The contract stays as it is until then.'),
            if (contract.stage == 'QUOTED') ...[
              FilledButton(
                onPressed: _busy ? null : _accept,
                child: const Text('Accept renewal'),
              ),
              const SizedBox(height: AppTheme.spaceS),
              TextField(
                controller: _note,
                minLines: 2,
                maxLines: 4,
                decoration: const InputDecoration(
                  labelText: 'What should change?',
                ),
              ),
              const SizedBox(height: AppTheme.spaceS),
              OutlinedButton(
                onPressed: _busy ? null : _change,
                child: const Text('Ask for a change'),
              ),
            ],
            if (contract.stage == 'ACCEPTED')
              const Text(
                  'You accepted the renewal. Ace Telecom will confirm the new dates.'),
            if (_error != null) ...[
              const SizedBox(height: AppTheme.spaceM),
              Text(_error!, style: const TextStyle(color: AppTheme.error)),
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _renew() => _run(() => ref
      .read(customerHomeRepositoryProvider)
      .renewContract(widget.contractId));

  Future<void> _accept() => _run(() => ref
      .read(customerHomeRepositoryProvider)
      .acceptRenewal(widget.contractId));

  Future<void> _change() async {
    if (_note.text.trim().isEmpty) {
      setState(() => _error = 'Write what should change.');
      return;
    }
    await _run(() => ref
        .read(customerHomeRepositoryProvider)
        .changeRenewal(widget.contractId, _note.text.trim()));
  }

  Future<void> _run(Future<CustomerContract> Function() action) async {
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await action();
      ref.invalidate(_contractFamily(widget.contractId));
    } catch (e) {
      if (mounted) setState(() => _error = _message(e));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Widget _row(String label, String value) {
    return Padding(
      padding: const EdgeInsets.only(bottom: AppTheme.spaceS),
      child: Row(
        children: [
          Expanded(
              child: Text(label,
                  style: const TextStyle(color: AppTheme.textSecondary))),
          Text(value),
        ],
      ),
    );
  }

  String _date(String iso) {
    final parsed = DateTime.tryParse(iso);
    if (parsed == null) return iso;
    return DateFormat('d MMM yyyy').format(parsed);
  }

  String _message(Object error) {
    if (error is AppException) return error.userMessage;
    return 'Could not update the contract. Try again.';
  }
}
