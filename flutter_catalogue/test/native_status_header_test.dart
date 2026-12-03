import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:service_catalogue/bridge/native_bridge.dart';
import 'package:service_catalogue/features/catalogue/widgets/native_status_header.dart';

void main() {
  testWidgets(
    'header shows connectivity and pending count from the native stream',
    (tester) async {
      final stream = Stream.value(
        const NativeStatus(online: false, pendingCount: 7),
      );

      await tester.pumpWidget(
        MaterialApp(
          home: Scaffold(body: NativeStatusHeader(status: stream)),
        ),
      );
      await tester.pump();

      expect(find.text('Offline'), findsOneWidget);
      expect(find.text('7 pending bookings'), findsOneWidget);
    },
  );
}
