import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

import '../../../bridge/native_bridge.dart';
import '../../../data/service.dart';
import '../bloc/service_list_cubit.dart';
import '../widgets/native_status_header.dart';
import 'service_detail_screen.dart';
import 'service_form_screen.dart';

class ServiceListScreen extends StatelessWidget {
  const ServiceListScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final bridge = context.read<NativeBridge>();
    final canEdit = context.select((ServiceListCubit c) => c.state.canEdit);
    return Scaffold(
      appBar: AppBar(
        title: const Text('Service Catalogue'),
        // Back from the root Flutter route returns to the native app.
        leading: BackButton(onPressed: () => SystemNavigator.pop()),
      ),
      floatingActionButton: canEdit
          ? FloatingActionButton.extended(
              onPressed: () => _openForm(context, null),
              icon: const Icon(Icons.add),
              label: const Text('New service'),
            )
          : null,
      body: BlocListener<ServiceListCubit, ServiceListState>(
        // Errors from actions on a loaded list (e.g. a 403 on the toggle) show as a snackbar.
        listenWhen: (prev, next) =>
            next.error != null && next.status == ListStatus.success,
        listener: (context, state) =>
            ScaffoldMessenger.of(context)
                .showSnackBar(SnackBar(content: Text(state.error!))),
        child: Column(
          children: [
            NativeStatusHeader(status: bridge.status),
            if (!canEdit)
              const ListTile(
                dense: true,
                leading: Icon(Icons.lock_outline),
                title: Text('View only. Only admins can change services.'),
              ),
            Padding(
              padding: const EdgeInsets.all(16),
              child: TextField(
                decoration: const InputDecoration(
                  prefixIcon: Icon(Icons.search),
                  labelText: 'Search services',
                  border: OutlineInputBorder(),
                ),
                onSubmitted: context.read<ServiceListCubit>().search,
              ),
            ),
            Expanded(
              child: BlocBuilder<ServiceListCubit, ServiceListState>(
                builder: (context, state) {
                  switch (state.status) {
                    case ListStatus.loading:
                      return const Center(child: CircularProgressIndicator());
                    case ListStatus.failure:
                      return Center(
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text(state.error ?? 'Something went wrong'),
                            TextButton(
                              onPressed: context.read<ServiceListCubit>().load,
                              child: const Text('Retry'),
                            ),
                          ],
                        ),
                      );
                    case ListStatus.success:
                      if (state.services.isEmpty) {
                        return const Center(child: Text('No services found'));
                      }
                      return RefreshIndicator(
                        onRefresh: context.read<ServiceListCubit>().load,
                        child: ListView.separated(
                          itemCount: state.services.length,
                          separatorBuilder: (_, _) => const Divider(height: 1),
                          itemBuilder: (context, i) =>
                              _ServiceTile(service: state.services[i]),
                        ),
                      );
                  }
                },
              ),
            ),
          ],
        ),
      ),
    );
  }
}

Future<void> _openForm(BuildContext context, Service? service) async {
  final cubit = context.read<ServiceListCubit>();
  final saved = await Navigator.of(context).push<Service>(
    MaterialPageRoute(builder: (_) => ServiceFormScreen(initial: service)),
  );
  if (saved != null) cubit.upsert(saved);
}

class _ServiceTile extends StatelessWidget {
  const _ServiceTile({required this.service});

  final Service service;

  @override
  Widget build(BuildContext context) {
    final canEdit = context.select((ServiceListCubit c) => c.state.canEdit);
    final scheme = Theme.of(context).colorScheme;
    return ListTile(
      leading: CircleAvatar(
        backgroundColor: service.active
            ? scheme.primaryContainer
            : scheme.surfaceContainerHighest,
        foregroundColor: service.active
            ? scheme.onPrimaryContainer
            : scheme.onSurfaceVariant,
        child: Text(service.name.isEmpty ? '?' : service.name[0].toUpperCase()),
      ),
      title: Text(
        service.name,
        style: service.active
            ? null
            : TextStyle(color: scheme.onSurfaceVariant),
      ),
      subtitle: Text(
        'Rs ${service.price.toStringAsFixed(0)} · ${service.durationMinutes} min'
        '${service.active ? '' : ' · Inactive'}',
      ),
      trailing: Switch(
        value: service.active,
        // Disabled (shown, not changeable) for STAFF.
        onChanged: canEdit
            ? (_) => context.read<ServiceListCubit>().toggleActive(service)
            : null,
      ),
      onTap: () => Navigator.of(context).push(
        MaterialPageRoute(
          builder: (_) => ServiceDetailScreen(
            service: service,
            onEdit: canEdit ? () => _openForm(context, service) : null,
          ),
        ),
      ),
    );
  }
}
