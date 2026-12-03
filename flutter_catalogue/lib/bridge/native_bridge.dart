import 'package:flutter/services.dart';

/// Status streamed from Kotlin over the EventChannel.
class NativeStatus {
  const NativeStatus({required this.online, required this.pendingCount});

  final bool online;
  final int pendingCount;

  factory NativeStatus.fromMap(Map<dynamic, dynamic> map) => NativeStatus(
    online: map['online'] as bool? ?? false,
    pendingCount: map['pendingCount'] as int? ?? 0,
  );
}

/// Abstraction over the platform channels so widgets and cubits can be tested
/// without a host app.
abstract class NativeBridge {
  /// Token is fetched per request and never stored on the Flutter side.
  Future<String?> getAuthToken();

  Future<String> getBaseUrl();

  /// "ADMIN", "STAFF" or null when signed out. Asked on every load, so a new sign-in
  /// with another role is picked up by the cached engine.
  Future<String?> getUserRole();

  Future<void> onServiceSaved({required String id, required bool isNew});

  Future<void> onUnauthorized();

  Stream<NativeStatus> get status;
}

/// Channel names must match FlutterContract.kt.
class MethodChannelNativeBridge implements NativeBridge {
  static const _methods = MethodChannel('com.ronit.serveeasyops/native');
  static const _events = EventChannel('com.ronit.serveeasyops/native_status');

  Stream<NativeStatus>? _status;

  @override
  Future<String?> getAuthToken() =>
      _methods.invokeMethod<String>('getAuthToken');

  @override
  Future<String> getBaseUrl() async =>
      await _methods.invokeMethod<String>('getBaseUrl') ?? '';

  @override
  Future<String?> getUserRole() => _methods.invokeMethod<String>('getUserRole');

  @override
  Future<void> onServiceSaved({required String id, required bool isNew}) =>
      _methods.invokeMethod('onServiceSaved', {'id': id, 'isNew': isNew});

  @override
  Future<void> onUnauthorized() => _methods.invokeMethod('onUnauthorized');

  @override
  Stream<NativeStatus> get status => _status ??= _events
      .receiveBroadcastStream()
      .map((event) => NativeStatus.fromMap(event as Map<dynamic, dynamic>))
      .asBroadcastStream();
}
