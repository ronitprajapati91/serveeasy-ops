                                                                                                                  import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

import 'bridge/native_bridge.dart';
import 'data/services_api.dart';
import 'features/catalogue/bloc/service_list_cubit.dart';
import 'features/catalogue/screens/service_list_screen.dart';

/// Same teal-blue brand as the native app (ui/theme/Color.kt), so moving between
/// Kotlin and Flutter screens doesn't change the look.
const _brandSeed = Color(0xFF0B6E99);
const _darkBackground = Color(0xFF0F1417);
const _lightBackground = Color(0xFFF6F9FC);

ThemeData _theme(Brightness brightness) {
  final dark = brightness == Brightness.dark;
  final scheme = ColorScheme.fromSeed(
    seedColor: _brandSeed,
    brightness: brightness,
    surface: dark ? _darkBackground : _lightBackground,
  );
  return ThemeData(
    colorScheme: scheme,
    useMaterial3: true,
    scaffoldBackgroundColor: scheme.surface,
    appBarTheme: AppBarTheme(
      backgroundColor: scheme.surface,
      scrolledUnderElevation: 0,
    ),
    inputDecorationTheme: const InputDecorationTheme(
      border: OutlineInputBorder(),
    ),
  );
}

class CatalogueApp extends StatelessWidget {
  const CatalogueApp({super.key, required this.bridge});

  final NativeBridge bridge;

  @override
  Widget build(BuildContext context) {
    return MultiRepositoryProvider(
      providers: [
        RepositoryProvider<NativeBridge>.value(value: bridge),
        RepositoryProvider<ServicesApi>(create: (_) => HttpServicesApi(bridge)),
      ],
      child: BlocProvider(
        create: (context) =>
            ServiceListCubit(context.read<ServicesApi>(), bridge)..load(),
        child: _ReloadOnResume(
          child: MaterialApp(
            title: 'Service Catalogue',
            debugShowCheckedModeBanner: false,
            theme: _theme(Brightness.light),
            darkTheme: _theme(Brightness.dark),
            home: const ServiceListScreen(),
          ),
        ),
      ),
    );
  }
}

/// The FlutterEngine is cached and outlives each visit, so reload the list and the
/// signed-in role every time the catalogue is opened again.
class _ReloadOnResume extends StatefulWidget {
  const _ReloadOnResume({required this.child});

  final Widget child;

  @override
  State<_ReloadOnResume> createState() => _ReloadOnResumeState();
}

class _ReloadOnResumeState extends State<_ReloadOnResume> {
  late final AppLifecycleListener _listener;

  @override
  void initState() {
    super.initState();
    _listener = AppLifecycleListener(
      onResume: () => context.read<ServiceListCubit>().load(),
    );
  }

  @override
  void dispose() {
    _listener.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => widget.child;
}
