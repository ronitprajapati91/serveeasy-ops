import 'package:equatable/equatable.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

import '../../../bridge/native_bridge.dart';
import '../../../data/service.dart';
import '../../../data/services_api.dart';

enum ListStatus { loading, success, failure }

class ServiceListState extends Equatable {
  const ServiceListState({
    this.status = ListStatus.loading,
    this.services = const [],
    this.query = '',
    this.error,
    this.canEdit = false,
  });

  final ListStatus status;
  final List<Service> services;
  final String query;
  final String? error;

  /// Only ADMIN may create, edit or (de)activate services; STAFF get a read-only catalogue.
  final bool canEdit;

  ServiceListState copyWith({
    ListStatus? status,
    List<Service>? services,
    String? query,
    String? error,
    bool? canEdit,
  }) => ServiceListState(
    status: status ?? this.status,
    services: services ?? this.services,
    query: query ?? this.query,
    error: error,
    canEdit: canEdit ?? this.canEdit,
  );

  @override
  List<Object?> get props => [status, services, query, error, canEdit];
}

class ServiceListCubit extends Cubit<ServiceListState> {
  ServiceListCubit(this._api, [this._bridge]) : super(const ServiceListState());

  final ServicesApi _api;
  final NativeBridge? _bridge;

  Future<void> load() async {
    emit(state.copyWith(status: ListStatus.loading));
    try {
      final services = await _api.list(query: state.query);
      final bridge = _bridge;
      final canEdit = bridge == null
          ? state.canEdit
          : await bridge.getUserRole() == 'ADMIN';
      emit(
        state.copyWith(
          status: ListStatus.success,
          services: services,
          canEdit: canEdit,
        ),
      );
    } catch (e) {
      emit(state.copyWith(status: ListStatus.failure, error: e.toString()));
    }
  }

  Future<void> search(String query) async {
    emit(state.copyWith(query: query));
    await load();
  }

  /// Optimistic toggle with rollback on failure.
  Future<void> toggleActive(Service service) async {
    final previous = state.services;
    emit(
      state.copyWith(
        services: [
          for (final s in previous)
            s.id == service.id ? s.copyWith(active: !s.active) : s,
        ],
      ),
    );
    try {
      await _api.setActive(service.id, !service.active);
    } catch (e) {
      emit(state.copyWith(services: previous, error: e.toString()));
    }
  }

  void upsert(Service saved) {
    final exists = state.services.any((s) => s.id == saved.id);
    emit(
      state.copyWith(
        services: exists
            ? [for (final s in state.services) s.id == saved.id ? saved : s]
            : [...state.services, saved],
      ),
    );
  }
}
