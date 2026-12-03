import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

import '../../../bridge/native_bridge.dart';
import '../../../data/service.dart';
import '../../../data/services_api.dart';
import '../bloc/service_form_cubit.dart';

class ServiceFormScreen extends StatefulWidget {
  const ServiceFormScreen({super.key, this.initial});

  final Service? initial;

  @override
  State<ServiceFormScreen> createState() => _ServiceFormScreenState();
}

class _ServiceFormScreenState extends State<ServiceFormScreen> {
  final _formKey = GlobalKey<FormState>();
  late final _name = TextEditingController(text: widget.initial?.name);
  late final _description = TextEditingController(
    text: widget.initial?.description,
  );
  late final _price = TextEditingController(
    text: widget.initial?.price.toStringAsFixed(0),
  );
  late final _duration = TextEditingController(
    text: widget.initial?.durationMinutes.toString(),
  );
  late bool _active = widget.initial?.active ?? true;

  @override
  void dispose() {
    _name.dispose();
    _description.dispose();
    _price.dispose();
    _duration.dispose();
    super.dispose();
  }

  Service _build() => Service(
    id: widget.initial?.id ?? '',
    name: _name.text.trim(),
    description: _description.text.trim().isEmpty
        ? null
        : _description.text.trim(),
    price: double.parse(_price.text),
    durationMinutes: int.parse(_duration.text),
    active: _active,
  );

  @override
  Widget build(BuildContext context) {
    return BlocProvider(
      create: (context) => ServiceFormCubit(
        context.read<ServicesApi>(),
        context.read<NativeBridge>(),
      ),
      child: BlocConsumer<ServiceFormCubit, ServiceFormState>(
        listener: (context, state) {
          if (state.saved != null) Navigator.of(context).pop(state.saved);
          if (state.error != null) {
            ScaffoldMessenger.of(context)
                .showSnackBar(SnackBar(content: Text(state.error!)));
          }
        },
        builder: (context, state) => Scaffold(
          appBar: AppBar(
            title: Text(
              widget.initial == null ? 'New service' : 'Edit service',
            ),
          ),
          // Save stays visible above the keyboard instead of scrolling away.
          bottomNavigationBar: SafeArea(
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
              child: FilledButton.icon(
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(48),
                ),
                onPressed: state.saving
                    ? null
                    : () {
                        if (_formKey.currentState!.validate()) {
                          context.read<ServiceFormCubit>().save(_build());
                        }
                      },
                icon: state.saving
                    ? const SizedBox.square(
                        dimension: 18,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : const Icon(Icons.check),
                label: Text(state.saving ? 'Saving…' : 'Save service'),
              ),
            ),
          ),
          body: Form(
            key: _formKey,
            child: ListView(
              padding: const EdgeInsets.all(16),
              children: [
                _Section(
                  title: 'Details',
                  children: [
                    TextFormField(
                      controller: _name,
                      textCapitalization: TextCapitalization.words,
                      decoration: const InputDecoration(
                        labelText: 'Name',
                        hintText: 'e.g. AC Repair',
                        prefixIcon: Icon(Icons.home_repair_service_outlined),
                      ),
                      validator: (v) =>
                          (v == null || v.trim().isEmpty) ? 'Required' : null,
                    ),
                    TextFormField(
                      controller: _description,
                      decoration: const InputDecoration(
                        labelText: 'Description',
                        hintText: 'What the technician does',
                        alignLabelWithHint: true,
                      ),
                      maxLines: 3,
                    ),
                  ],
                ),
                _Section(
                  title: 'Price and time',
                  children: [
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Expanded(
                          child: TextFormField(
                            controller: _price,
                            decoration: const InputDecoration(
                              labelText: 'Price',
                              prefixText: 'Rs ',
                            ),
                            keyboardType: TextInputType.number,
                            validator: (v) =>
                                (double.tryParse(v ?? '') ?? 0) <= 0
                                ? 'Above 0'
                                : null,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: TextFormField(
                            controller: _duration,
                            decoration: const InputDecoration(
                              labelText: 'Duration',
                              suffixText: 'min',
                            ),
                            keyboardType: TextInputType.number,
                            validator: (v) => (int.tryParse(v ?? '') ?? 0) <= 0
                                ? 'Above 0'
                                : null,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
                _Section(
                  title: 'Availability',
                  children: [
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Active'),
                      subtitle: Text(
                        _active
                            ? 'Customers can book this service'
                            : 'Hidden from customers',
                      ),
                      value: _active,
                      onChanged: (v) => setState(() => _active = v),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

/// A titled card that groups related fields.
class _Section extends StatelessWidget {
  const _Section({required this.title, required this.children});

  final String title;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Card(
      margin: const EdgeInsets.only(bottom: 16),
      elevation: 0,
      color: theme.colorScheme.surfaceContainer,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(title, style: theme.textTheme.titleSmall),
            const SizedBox(height: 12),
            for (final (i, child) in children.indexed) ...[
              if (i > 0) const SizedBox(height: 12),
              child,
            ],
          ],
        ),
      ),
    );
  }
}
