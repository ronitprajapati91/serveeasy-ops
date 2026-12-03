import 'package:bloc_test/bloc_test.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:service_catalogue/data/service.dart';
import 'package:service_catalogue/data/services_api.dart';
import 'package:service_catalogue/features/catalogue/bloc/service_list_cubit.dart';

class _MockApi extends Mock implements ServicesApi {}

void main() {
  const ac = Service(
    id: 's-1',
    name: 'AC Repair',
    price: 2500,
    durationMinutes: 90,
    active: true,
  );
  late _MockApi api;

  setUp(() => api = _MockApi());

  blocTest<ServiceListCubit, ServiceListState>(
    'load emits loading then success',
    build: () {
      when(() => api.list(query: any(named: 'query')))
          .thenAnswer((_) async => [ac]);
      return ServiceListCubit(api);
    },
    act: (cubit) => cubit.load(),
    expect: () => [
      const ServiceListState(status: ListStatus.loading),
      const ServiceListState(status: ListStatus.success, services: [ac]),
    ],
  );

  blocTest<ServiceListCubit, ServiceListState>(
    'toggleActive rolls back when the API fails',
    build: () {
      when(() => api.setActive('s-1', false))
          .thenThrow(ApiException(403, 'Only admins'));
      return ServiceListCubit(api);
    },
    seed: () =>
        const ServiceListState(status: ListStatus.success, services: [ac]),
    act: (cubit) => cubit.toggleActive(ac),
    expect: () => [
      ServiceListState(
        status: ListStatus.success,
        services: [ac.copyWith(active: false)],
      ),
      const ServiceListState(
        status: ListStatus.success,
        services: [ac],
        error: 'Only admins',
      ),
    ],
  );
}
