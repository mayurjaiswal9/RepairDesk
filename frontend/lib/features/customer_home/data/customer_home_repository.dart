import 'package:dio/dio.dart';
import 'package:riverpod_annotation/riverpod_annotation.dart';

import '../../../core/error/app_exception.dart';
import '../../../core/network/api_client.dart';

part 'customer_home_repository.g.dart';

@riverpod
CustomerHomeRepository customerHomeRepository(Ref ref) =>
    CustomerHomeRepository(ref.watch(apiClientProvider));

class RepairListItem {
  final String referenceNumber;
  final String deviceCategoryName;
  final String friendlyStatus;
  final String? submittedAt;
  final String? updatedAt;
  final bool showStatus;

  const RepairListItem({
    required this.referenceNumber,
    required this.deviceCategoryName,
    required this.friendlyStatus,
    this.submittedAt,
    this.updatedAt,
    this.showStatus = true,
  });

  factory RepairListItem.fromJson(Map<String, dynamic> json) => RepairListItem(
        referenceNumber: json['referenceNumber'] as String,
        deviceCategoryName: json['deviceCategoryName'] as String,
        friendlyStatus: json['friendlyStatus'] as String,
        submittedAt: json['submittedAt'] as String?,
        updatedAt: json['updatedAt'] as String?,
        showStatus: json['showStatus'] as bool? ?? true,
      );
}

class CustomerPortalFeatures {
  final bool serviceRequests;
  final bool quotations;
  final bool payments;
  final bool feedback;
  final bool liveTracking;
  final bool jobStatus;
  final bool technicianDetails;
  final bool serviceHistory;
  final bool amc;

  const CustomerPortalFeatures({
    required this.serviceRequests,
    required this.quotations,
    required this.payments,
    required this.feedback,
    required this.liveTracking,
    required this.jobStatus,
    required this.technicianDetails,
    required this.serviceHistory,
    required this.amc,
  });

  factory CustomerPortalFeatures.fromJson(Map<String, dynamic> json) =>
      CustomerPortalFeatures(
        serviceRequests: json['serviceRequests'] as bool? ?? true,
        quotations: json['quotations'] as bool? ?? true,
        payments: json['payments'] as bool? ?? false,
        feedback: json['feedback'] as bool? ?? true,
        liveTracking: json['liveTracking'] as bool? ?? false,
        jobStatus: json['jobStatus'] as bool? ?? true,
        technicianDetails: json['technicianDetails'] as bool? ?? true,
        serviceHistory: json['serviceHistory'] as bool? ?? true,
        amc: json['amc'] as bool? ?? true,
      );
}

class ServiceHistoryPage {
  final List<ServiceHistoryItem> items;
  final bool hasNext;
  const ServiceHistoryPage({required this.items, required this.hasNext});

  factory ServiceHistoryPage.fromJson(Map<String, dynamic> json) => ServiceHistoryPage(
        items: (json['items'] as List<dynamic>? ?? [])
            .cast<Map<String, dynamic>>()
            .map(ServiceHistoryItem.fromJson)
            .toList(),
        hasNext: json['hasNext'] as bool? ?? false,
      );
}

class ServiceHistoryItem {
  final String referenceNumber;
  final String deviceType;
  final String summary;
  final String? technicianName;
  final String status;
  final String? completedAt;

  const ServiceHistoryItem({
    required this.referenceNumber,
    required this.deviceType,
    required this.summary,
    this.technicianName,
    required this.status,
    this.completedAt,
  });

  factory ServiceHistoryItem.fromJson(Map<String, dynamic> json) => ServiceHistoryItem(
        referenceNumber: json['referenceNumber'] as String,
        deviceType: json['deviceType'] as String? ?? '',
        summary: json['summary'] as String? ?? '',
        technicianName: json['technicianName'] as String?,
        status: json['status'] as String? ?? 'Completed',
        completedAt: json['completedAt'] as String?,
      );
}

class ServiceHistoryDetail {
  final String referenceNumber;
  final String deviceType;
  final String? deviceBrand;
  final String? deviceModel;
  final String? issueDescription;
  final String? resolutionSummary;
  final String? technicianName;
  final String? completedAt;
  final String? requestId;

  const ServiceHistoryDetail({
    required this.referenceNumber,
    required this.deviceType,
    this.deviceBrand,
    this.deviceModel,
    this.issueDescription,
    this.resolutionSummary,
    this.technicianName,
    this.completedAt,
    this.requestId,
  });

  factory ServiceHistoryDetail.fromJson(Map<String, dynamic> json) => ServiceHistoryDetail(
        referenceNumber: json['referenceNumber'] as String,
        deviceType: json['deviceType'] as String? ?? '',
        deviceBrand: json['deviceBrand'] as String?,
        deviceModel: json['deviceModel'] as String?,
        issueDescription: json['issueDescription'] as String?,
        resolutionSummary: json['resolutionSummary'] as String?,
        technicianName: json['technicianName'] as String?,
        completedAt: json['completedAt'] as String?,
        requestId: json['requestId'] as String?,
      );
}

class QuotationDeviceType {
  final String id;
  final String name;
  const QuotationDeviceType({required this.id, required this.name});

  factory QuotationDeviceType.fromJson(Map<String, dynamic> json) =>
      QuotationDeviceType(id: json['id'] as String, name: json['name'] as String);
}

class SubmittedQuotation {
  final String referenceNumber;
  final String message;
  const SubmittedQuotation({required this.referenceNumber, required this.message});
}

class CustomerHomeRepository {
  CustomerHomeRepository(this._dio);
  final Dio _dio;

  Future<CustomerPortalFeatures> portal() async {
    try {
      final res = await _dio.get<Map<String, dynamic>>('/me/portal');
      return CustomerPortalFeatures.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<List<QuotationDeviceType>> quotationDeviceTypes() async {
    try {
      final res = await _dio.get<List<dynamic>>('/me/quotation-device-types');
      return res.data!
          .cast<Map<String, dynamic>>()
          .map(QuotationDeviceType.fromJson)
          .toList();
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<SubmittedQuotation> submitQuotation(String deviceTypeId, String details) async {
    try {
      final res = await _dio.post<Map<String, dynamic>>(
        '/me/quotations',
        data: {
          'deviceTypeId': deviceTypeId,
          'details': details.trim().isEmpty ? null : details.trim(),
        },
      );
      final body = res.data ?? const <String, dynamic>{};
      return SubmittedQuotation(
        referenceNumber: body['referenceNumber'] as String? ?? '',
        message: body['message'] as String? ??
            'Your quotation request has been submitted successfully. Our team will review your request and contact you shortly.',
      );
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<ServiceHistoryPage> serviceHistory({int page = 0}) async {
    try {
      final res = await _dio.get<Map<String, dynamic>>(
        '/me/service-history',
        queryParameters: {'page': page, 'size': 20},
      );
      return ServiceHistoryPage.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<ServiceHistoryDetail> serviceHistoryDetail(String referenceNumber) async {
    try {
      final res = await _dio.get<Map<String, dynamic>>('/me/service-history/$referenceNumber');
      return ServiceHistoryDetail.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<List<RepairListItem>> myRepairs() async {
    try {
      final res = await _dio.get<List<dynamic>>('/me/repairs');
      return res.data!
          .cast<Map<String, dynamic>>()
          .map(RepairListItem.fromJson)
          .toList();
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<RepairDetail> repairDetail(String referenceNumber) async {
    try {
      final res = await _dio
          .get<Map<String, dynamic>>('/me/repairs/$referenceNumber');
      return RepairDetail.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  /// The technician on the way to this repair. Idle when they are not travelling.
  Future<CustomerLiveTrack> liveTrack(String referenceNumber) async {
    try {
      final res = await _dio
          .get<Map<String, dynamic>>('/me/repairs/$referenceNumber/live-track');
      return CustomerLiveTrack.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }

  Future<CustomerContracts> myContracts() async {
    try {
      final res = await _dio.get<Map<String, dynamic>>('/me/amc');
      return CustomerContracts.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException
          ? e.error as AppException
          : AppException.fromDioError(e);
    }
  }

  Future<CustomerContract> contract(String id) async {
    try {
      final res = await _dio.get<Map<String, dynamic>>('/me/amc/$id');
      return CustomerContract.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException
          ? e.error as AppException
          : AppException.fromDioError(e);
    }
  }

  Future<CustomerContract> renewContract(String id) async {
    try {
      final res = await _dio.post<Map<String, dynamic>>('/me/amc/$id/renew');
      return CustomerContract.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException
          ? e.error as AppException
          : AppException.fromDioError(e);
    }
  }

  Future<CustomerContract> acceptRenewal(String id) async {
    try {
      final res = await _dio.post<Map<String, dynamic>>('/me/amc/$id/accept');
      return CustomerContract.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException
          ? e.error as AppException
          : AppException.fromDioError(e);
    }
  }

  Future<CustomerContract> changeRenewal(String id, String note) async {
    try {
      final res = await _dio.post<Map<String, dynamic>>(
        '/me/amc/$id/change',
        data: {'note': note},
      );
      return CustomerContract.fromJson(res.data!);
    } on DioException catch (e) {
      throw e.error is AppException
          ? e.error as AppException
          : AppException.fromDioError(e);
    }
  }

  Future<void> provideInfo(String referenceNumber, String message) async {
    try {
      await _dio.post<void>(
        '/me/repairs/$referenceNumber/provide-info',
        data: {'message': message},
      );
    } on DioException catch (e) {
      throw e.error is AppException ? e.error as AppException : AppException.fromDioError(e);
    }
  }
}

class CustomerContracts {
  final bool enabled;
  final List<CustomerContract> contracts;

  const CustomerContracts({required this.enabled, required this.contracts});

  factory CustomerContracts.fromJson(Map<String, dynamic> json) =>
      CustomerContracts(
        enabled: json['enabled'] as bool? ?? false,
        contracts: (json['contracts'] as List<dynamic>? ?? [])
            .cast<Map<String, dynamic>>()
            .map(CustomerContract.fromJson)
            .toList(),
      );
}

class CustomerContract {
  final String id;
  final String referenceNumber;
  final String site;
  final String equipment;
  final String startsOn;
  final String endsOn;
  final int visitsIncluded;
  final int visitsUsed;
  final bool labourCovered;
  final bool partsCovered;
  final String stage;
  final String stageLabel;
  final String? renewalNote;

  const CustomerContract({
    required this.id,
    required this.referenceNumber,
    required this.site,
    required this.equipment,
    required this.startsOn,
    required this.endsOn,
    required this.visitsIncluded,
    required this.visitsUsed,
    required this.labourCovered,
    required this.partsCovered,
    required this.stage,
    required this.stageLabel,
    this.renewalNote,
  });

  factory CustomerContract.fromJson(Map<String, dynamic> json) =>
      CustomerContract(
        id: json['id'] as String,
        referenceNumber: json['referenceNumber'] as String,
        site: json['site'] as String? ?? '',
        equipment: json['equipment'] as String? ?? '',
        startsOn: json['startsOn'] as String? ?? '',
        endsOn: json['endsOn'] as String? ?? '',
        visitsIncluded: (json['visitsIncluded'] as num?)?.toInt() ?? 0,
        visitsUsed: (json['visitsUsed'] as num?)?.toInt() ?? 0,
        labourCovered: json['labourCovered'] as bool? ?? false,
        partsCovered: json['partsCovered'] as bool? ?? false,
        stage: json['stage'] as String? ?? '',
        stageLabel: json['stageLabel'] as String? ?? '',
        renewalNote: json['renewalNote'] as String?,
      );
}

class RepairDetail {
  final String? requestId;
  final String referenceNumber;
  final String deviceCategoryName;
  final String? deviceBrand;
  final String? deviceModel;
  final String? issueDescription;
  final String friendlyStatus;
  final bool showStatus;
  final String? technicianName;
  final bool canProvideInfo;
  final String? rejectionMessage;
  final String? infoRequestedMessage;
  final List<StatusHistoryItem> statusHistory;
  final String? submittedAt;
  final String? updatedAt;

  const RepairDetail({
    this.requestId,
    required this.referenceNumber,
    required this.deviceCategoryName,
    this.deviceBrand,
    this.deviceModel,
    this.issueDescription,
    required this.friendlyStatus,
    this.showStatus = true,
    this.technicianName,
    required this.canProvideInfo,
    this.rejectionMessage,
    this.infoRequestedMessage,
    required this.statusHistory,
    this.submittedAt,
    this.updatedAt,
  });

  factory RepairDetail.fromJson(Map<String, dynamic> json) => RepairDetail(
        requestId: json['requestId'] as String?,
        referenceNumber: json['referenceNumber'] as String,
        deviceCategoryName: json['deviceCategoryName'] as String,
        deviceBrand: json['deviceBrand'] as String?,
        deviceModel: json['deviceModel'] as String?,
        issueDescription: json['issueDescription'] as String?,
        friendlyStatus: json['friendlyStatus'] as String,
        showStatus: json['showStatus'] as bool? ?? true,
        technicianName: json['technicianName'] as String?,
        canProvideInfo: json['canProvideInfo'] as bool? ?? false,
        rejectionMessage: json['rejectionMessage'] as String?,
        infoRequestedMessage: json['infoRequestedMessage'] as String?,
        statusHistory: (json['statusHistory'] as List<dynamic>? ?? [])
            .cast<Map<String, dynamic>>()
            .map(StatusHistoryItem.fromJson)
            .toList(),
        submittedAt: json['submittedAt'] as String?,
        updatedAt: json['updatedAt'] as String?,
      );
}

class CustomerLiveTrack {
  final bool travelling;
  final String? technicianName;
  final double? latitude;
  final double? longitude;
  final double? destinationLatitude;
  final double? destinationLongitude;
  final List<List<double>> route;

  const CustomerLiveTrack({
    required this.travelling,
    this.technicianName,
    this.latitude,
    this.longitude,
    this.destinationLatitude,
    this.destinationLongitude,
    required this.route,
  });

  factory CustomerLiveTrack.fromJson(Map<String, dynamic> json) {
    final raw = json['route'];
    final route = <List<double>>[];
    if (raw is List) {
      for (final point in raw) {
        if (point is List && point.length >= 2) {
          route.add([(point[0] as num).toDouble(), (point[1] as num).toDouble()]);
        }
      }
    }
    double? numOf(String key) {
      final value = json[key];
      return value is num ? value.toDouble() : null;
    }

    return CustomerLiveTrack(
      travelling: json['travelling'] as bool? ?? false,
      technicianName: json['technicianName'] as String?,
      latitude: numOf('latitude'),
      longitude: numOf('longitude'),
      destinationLatitude: numOf('destinationLatitude'),
      destinationLongitude: numOf('destinationLongitude'),
      route: route,
    );
  }
}

class StatusHistoryItem {
  final String action;
  final String? detail;
  final String occurredAt;

  const StatusHistoryItem({
    required this.action,
    this.detail,
    required this.occurredAt,
  });

  factory StatusHistoryItem.fromJson(Map<String, dynamic> json) =>
      StatusHistoryItem(
        action: json['action'] as String,
        detail: json['detail'] as String?,
        occurredAt: json['occurredAt'] as String,
      );
}
