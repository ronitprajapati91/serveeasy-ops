import 'dart:convert';

import 'package:http/http.dart' as http;

import '../bridge/native_bridge.dart';
import 'service.dart';

class ApiException implements Exception {
  ApiException(this.statusCode, this.message);

  final int statusCode;
  final String message;

  @override
  String toString() => message;
}

abstract class ServicesApi {
  Future<List<Service>> list({String query = '', int page = 1});

  Future<Service> save(Service service);

  Future<Service> setActive(String id, bool active);
}

/// Calls the same backend as the native app. Base URL and token come from Kotlin
/// over the MethodChannel on every request.
class HttpServicesApi implements ServicesApi {
  HttpServicesApi(this._bridge, {http.Client? client})
    : _client = client ?? http.Client();

  final NativeBridge _bridge;
  final http.Client _client;

  Future<Map<String, String>> _headers() async {
    final token = await _bridge.getAuthToken();
    return {
      'Content-Type': 'application/json',
      if (token != null) 'Authorization': 'Bearer $token',
    };
  }

  Future<Uri> _uri(String path, [Map<String, String>? query]) async {
    final base = Uri.parse(await _bridge.getBaseUrl());
    return base.resolve(path).replace(queryParameters: query);
  }

  Future<dynamic> _send(Future<http.Response> Function() request) async {
    final response = await request();
    if (response.statusCode == 401) {
      await _bridge.onUnauthorized();
    }
    if (response.statusCode >= 400) {
      String message = 'Request failed (${response.statusCode})';
      try {
        message =
            (jsonDecode(response.body) as Map<String, dynamic>)['message']
                as String? ??
            message;
      } catch (_) {}
      throw ApiException(response.statusCode, message);
    }
    return jsonDecode(response.body);
  }

  @override
  Future<List<Service>> list({String query = '', int page = 1}) async {
    final uri = await _uri('services', {
      'page': '$page',
      if (query.isNotEmpty) 'q': query,
    });
    final body = await _send(
      () async => _client.get(uri, headers: await _headers()),
    );
    return (body['data'] as List)
        .map((e) => Service.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  @override
  Future<Service> save(Service service) async {
    final headers = await _headers();
    final payload = jsonEncode(service.toJson());
    final body = service.isNew
        ? await _send(
            () async => _client.post(
              await _uri('services'),
              headers: headers,
              body: payload,
            ),
          )
        : await _send(
            () async => _client.put(
              await _uri('services/${service.id}'),
              headers: headers,
              body: payload,
            ),
          );
    return Service.fromJson(body as Map<String, dynamic>);
  }

  @override
  Future<Service> setActive(String id, bool active) async {
    final uri = await _uri('services/$id/active');
    final body = await _send(
      () async => _client.patch(
        uri,
        headers: await _headers(),
        body: jsonEncode({'active': active}),
      ),
    );
    return Service.fromJson(body as Map<String, dynamic>);
  }
}
