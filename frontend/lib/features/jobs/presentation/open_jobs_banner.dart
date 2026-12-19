import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../shared/theme/app_theme.dart';
import '../data/jobs_repository.dart';

final openCarryoverProvider = FutureProvider.autoDispose<OpenCarryover>(
  (ref) => ref.watch(jobsRepositoryProvider).openCarryover(),
);

/// One warning row. It is not a list and it does not expand.
class OpenJobsBanner extends ConsumerWidget {
  const OpenJobsBanner({super.key, required this.onShow});

  final ValueChanged<String> onShow;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final carry = ref.watch(openCarryoverProvider);
    return carry.maybeWhen(
      data: (warning) {
        if (!warning.visible) return const SizedBox.shrink();
        final jobs = warning.count == 1 ? 'job is' : 'jobs are';
        return Padding(
          padding: const EdgeInsets.fromLTRB(
              AppTheme.spaceM, AppTheme.spaceS, AppTheme.spaceM, 0),
          child: Material(
            color: const Color(0xFFFFF4E5),
            borderRadius: BorderRadius.circular(12),
            child: Padding(
              padding: const EdgeInsets.only(left: AppTheme.spaceM),
              child: Row(
                children: [
                  const Icon(Icons.warning_amber_rounded,
                      color: AppTheme.warning, size: 20),
                  const SizedBox(width: AppTheme.spaceS),
                  Expanded(
                    child: Text(
                      '${warning.count} $jobs still open and older than 5 days',
                      style: const TextStyle(
                        color: Color(0xFF8A4B08),
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                  TextButton(
                    onPressed: () => onShow(warning.through!),
                    child: const Text('Show'),
                  ),
                ],
              ),
            ),
          ),
        );
      },
      orElse: () => const SizedBox.shrink(),
    );
  }
}
