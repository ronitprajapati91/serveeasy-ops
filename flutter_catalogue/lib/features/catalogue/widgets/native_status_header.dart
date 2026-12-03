import 'package:flutter/material.dart';

import '../../../bridge/native_bridge.dart';

/// Header fed by the Kotlin EventChannel: connectivity + live pending-booking count.
class NativeStatusHeader extends StatelessWidget {
  const NativeStatusHeader({super.key, required this.status});

  final Stream<NativeStatus> status;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return StreamBuilder<NativeStatus>(
      stream: status,
      builder: (context, snapshot) {
        final data = snapshot.data;
        if (data == null) return const SizedBox.shrink();
        final online = data.online;
        final bg = online ? scheme.primaryContainer : scheme.errorContainer;
        final fg = online ? scheme.onPrimaryContainer : scheme.onErrorContainer;
        return Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 0),
          child: Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            decoration: BoxDecoration(
              color: bg,
              borderRadius: BorderRadius.circular(12),
            ),
            child: Row(
              children: [
                Icon(
                  online ? Icons.cloud_done : Icons.cloud_off,
                  size: 18,
                  color: fg,
                ),
                const SizedBox(width: 8),
                Text(
                  online ? 'Online' : 'Offline',
                  style: TextStyle(color: fg),
                ),
                const Spacer(),
                Icon(Icons.schedule, size: 16, color: fg),
                const SizedBox(width: 4),
                Text(
                  '${data.pendingCount} pending bookings',
                  key: const Key('pendingCount'),
                  style: TextStyle(color: fg, fontWeight: FontWeight.w600),
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}
