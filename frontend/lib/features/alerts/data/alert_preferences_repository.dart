import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/network/api_client.dart';

final alertPreferencesRepositoryProvider = Provider<AlertPreferencesRepository>((ref) {
  return AlertPreferencesRepository(ref.watch(apiClientProvider));
});

class AlertCategoryPreference {
  AlertCategoryPreference({
    required this.key,
    required this.label,
    required this.description,
    required this.mobilePush,
    required this.sms,
  });

  final String key;
  final String label;
  final String description;
  bool mobilePush;
  bool sms;

  factory AlertCategoryPreference.fromJson(Map<String, dynamic> json) {
    return AlertCategoryPreference(
      key: json['key'] as String? ?? '',
      label: json['label'] as String? ?? '',
      description: json['description'] as String? ?? '',
      mobilePush: json['mobilePush'] == true,
      sms: json['sms'] == true,
    );
  }

  Map<String, dynamic> toJson() => {
        'key': key,
        'mobilePush': mobilePush,
        'sms': sms,
      };
}

class AlertPreferences {
  AlertPreferences({required this.smsAvailable, required this.categories});

  final bool smsAvailable;
  final List<AlertCategoryPreference> categories;

  factory AlertPreferences.fromJson(Map<String, dynamic> json) {
    final raw = json['categories'];
    final categories = raw is List
        ? raw
            .whereType<Map>()
            .map((item) => AlertCategoryPreference.fromJson(Map<String, dynamic>.from(item)))
            .toList()
        : <AlertCategoryPreference>[];
    return AlertPreferences(
      smsAvailable: json['smsAvailable'] == true,
      categories: categories,
    );
  }
}

class AlertPreferencesRepository {
  AlertPreferencesRepository(this._dio);
  final Dio _dio;

  Future<AlertPreferences> load() async {
    final response = await _dio.get<Map<String, dynamic>>('/me/alert-preferences');
    return AlertPreferences.fromJson(response.data ?? const {});
  }

  Future<AlertPreferences> save(List<AlertCategoryPreference> categories) async {
    final response = await _dio.put<Map<String, dynamic>>(
      '/me/alert-preferences',
      data: {'categories': categories.map((item) => item.toJson()).toList()},
    );
    return AlertPreferences.fromJson(response.data ?? const {});
  }
}
