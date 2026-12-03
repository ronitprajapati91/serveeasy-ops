import 'package:equatable/equatable.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

import '../../../bridge/native_bridge.dart';
import '../../../data/service.dart';
import '../../../data/services_api.dart';

class ServiceFormState extends Equatable {
  const ServiceFormState({this.saving = false, this.saved, this.error});

  final bool saving;
  final Service? saved;
  final String? error;

  @override
  List<Object?> get props => [saving, saved, error];
}

class ServiceFormCubit extends Cubit<ServiceFormState> {
  ServiceFormCubit(this._api, this._bridge) : super(const ServiceFormState());

  final ServicesApi _api;
  final NativeBridge _bridge;

  Future<void> save(Service service) async {
    emit(const ServiceFormState(saving: true));
    try {
      final saved = await _api.save(service);
      // Tell Kotlin so the native dashboard refreshes and analytics logs service_saved.
      await _bridge.onServiceSaved(id: saved.id, isNew: service.isNew);
      emit(ServiceFormState(saved: saved));
    } catch (e) {
      emit(ServiceFormState(error: e.toString()));
    }
  }
}
