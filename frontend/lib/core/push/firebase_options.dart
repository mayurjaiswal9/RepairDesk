import 'package:firebase_core/firebase_core.dart';

/// Android client settings for com.acetelecom.repairdesk.
/// System popups stay off until [configured] is true.
class FirebasePushOptions {
  static const configured = true;

  static const FirebaseOptions options = FirebaseOptions(
    apiKey: 'AIzaSyBybavFYB8I89qpWTB9ZdpSoE4A13l9Ppw',
    appId: '1:646600807148:android:7122da864eef03a3a70bc9',
    messagingSenderId: '646600807148',
    projectId: 'tezvoflow',
  );
}
