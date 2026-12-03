import 'package:flutter_test/flutter_test.dart';
import 'package:service_catalogue/data/service.dart';

void main() {
  test('Service round-trips through JSON using the API field names', () {
    final json = {
      'id': 's-1',
      'name': 'AC Repair',
      'description': null,
      'price': 2500,
      'duration_minutes': 90,
      'active': true,
    };
    final service = Service.fromJson(json);

    expect(service.price, 2500.0);
    expect(service.durationMinutes, 90);
    expect(service.toJson()['duration_minutes'], 90);
    expect(Service.fromJson(service.toJson()), service);
  });

  test('a service without id is new', () {
    const s = Service(
      id: '',
      name: 'x',
      price: 1,
      durationMinutes: 1,
      active: true,
    );
    expect(s.isNew, isTrue);
  });
}
