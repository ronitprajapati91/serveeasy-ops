import 'package:flutter/material.dart';

import 'app.dart';
import 'bridge/native_bridge.dart';

/// Entry point run by the cached FlutterEngine created in Kotlin (FlutterEngineManager).
void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(CatalogueApp(bridge: MethodChannelNativeBridge()));
}
