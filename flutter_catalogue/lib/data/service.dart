import 'package:equatable/equatable.dart';

class Service extends Equatable {
  const Service({
    required this.id,
    required this.name,
    this.description,
    required this.price,
    required this.durationMinutes,
    required this.active,
  });

  final String id;
  final String name;
  final String? description;
  final double price;
  final int durationMinutes;
  final bool active;

  bool get isNew => id.isEmpty;

  factory Service.fromJson(Map<String, dynamic> json) => Service(
    id: json['id'] as String,
    name: json['name'] as String,
    description: json['description'] as String?,
    price: (json['price'] as num).toDouble(),
    durationMinutes: json['duration_minutes'] as int,
    active: json['active'] as bool,
  );

  Map<String, dynamic> toJson() => {
    'id': id,
    'name': name,
    'description': description,
    'price': price,
    'duration_minutes': durationMinutes,
    'active': active,
  };

  Service copyWith({
    String? name,
    String? description,
    double? price,
    int? durationMinutes,
    bool? active,
  }) => Service(
    id: id,
    name: name ?? this.name,
    description: description ?? this.description,
    price: price ?? this.price,
    durationMinutes: durationMinutes ?? this.durationMinutes,
    active: active ?? this.active,
  );

  @override
  List<Object?> get props => [
    id,
    name,
    description,
    price,
    durationMinutes,
    active,
  ];
}
