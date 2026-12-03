import 'package:bloc_test/bloc_test.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:service_catalogue/bridge/native_bridge.dart';
import 'package:service_catalogue/data/service.dart';
import 'package:service_catalogue/data/services_api.dart';
import 'package:service_catalogue/features/catalogue/bloc/service_list_cubit.dart';
import 'package:service_catalogue/features/catalogue/screens/service_list_screen.dart';

class _MockApi extends Mock implements ServicesApi {}

class _MockBridge extends Mock implements NativeBridge {}

void main() {
  const ac = Service(
    id: 's-1',
    name: 'AC Repair',
    price: 2500,
    durationMinutes: 90,
    active: true,
  );
  late _MockApi api;
  late _MockBridge bridge;

  setUp(() {
    api = _MockApi();
    bridge = _MockBridge();
    when(() => api.list(query: any(named: 'query')))
        .thenAnswer((_) async => [ac]);
    when(() => bridge.status).thenAnswer((_) => const Stream.empty());
  });

  blocTest<ServiceListCubit, ServiceListState>(
    'admin can edit the catalogue',
    build: () {
      when(() => bridge.getUserRole()).thenAnswer((_) async => 'ADMIN');
      return ServiceListCubit(api, bridge);
    },
    act: (cubit) => cubit.load(),
    expect: () => [
      const ServiceListState(status: ListStatus.loading),
      const ServiceListState(
        status: ListStatus.success,
        services: [ac],
        canEdit: true,
      ),
    ],
  );

  blocTest<ServiceListCubit, ServiceListState>(
    'staff get a read-only catalogue',
    build: () {
      when(() => bridge.getUserRole()).thenAnswer((_) async => 'STAFF');
      return ServiceListCubit(api, bridge);
    },
    act: (cubit) => cubit.load(),
    expect: () => [
      const ServiceListState(status: ListStatus.loading),
      const ServiceListState(
        status: ListStatus.success,
        services: [ac],
        canEdit: false,
      ),
    ],
  );

  Future<void> pumpList(WidgetTester tester, {required bool canEdit}) async {
    final cubit = ServiceListCubit(api)
      ..emit(
        ServiceListState(
          status: ListStatus.success,
          services: const [ac],
          canEdit: canEdit,
        ),
      );
    await tester.pumpWidget(
      RepositoryProvider<NativeBridge>.value(
        value: bridge,
        child: BlocProvider.value(
          value: cubit,
          child: const MaterialApp(home: ServiceListScreen()),
        ),
      ),
    );
  }

  testWidgets(
    'staff see no create button, a disabled toggle and a view-only note',
    (tester) async {
      await pumpList(tester, canEdit: false);

      expect(find.text('New service'), findsNothing);
      expect(
        find.text('View only. Only admins can change services.'),
        findsOneWidget,
      );
      expect(tester.widget<Switch>(find.byType(Switch)).onChanged, isNull);
    },
  );

  testWidgets('admins see the create button and an enabled toggle', (
    tester,
  ) async {
    await pumpList(tester, canEdit: true);

    expect(find.text('New service'), findsOneWidget);
    expect(find.textContaining('View only'), findsNothing);
    expect(tester.widget<Switch>(find.byType(Switch)).onChanged, isNotNull);
  });
}
