import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:repairdesk/main.dart' as app;

/// Local phone release walk A-02 to A-22.
/// Does not submit a request, start a day, start travel, press Start Repair, or press Mark Complete.
void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  const seedPassword = String.fromEnvironment('RD_SEED_PASSWORD', defaultValue: 'Local\$1234');
  const adminPassword = String.fromEnvironment('RD_ADMIN_PASSWORD', defaultValue: 'Admin\$1234');

  testWidgets('local phone release walk', (tester) async {
    app.main();
    await _settle(tester);
    await _ensureSignedOut(tester);

    expect(find.text('Ace Smart Care - Customer Service APP'), findsOneWidget);
    expect(find.text('Sign In'), findsOneWidget);

    await _signIn(tester, 'meera', seedPassword);
    await _waitFor(tester, find.text('New Request'));
    await _waitFor(tester, find.text('Service history'));
    await _waitFor(tester, find.text('Request quotation'));

    await tester.tap(find.byTooltip('Account'));
    await _waitFor(tester, find.text('Sign Out'));
    expect(find.text('Account'), findsWidgets);
    expect(find.text('Change Mobile Number'), findsOneWidget);
    expect(find.text('Change Password'), findsOneWidget);
    expect(find.text('Customer'), findsWidgets);
    await _back(tester);
    await _settle(tester);

    await tester.tap(find.text('New Request'));
    await _waitFor(tester, find.text('New Repair Request'));
    await _waitFor(tester, find.text('Find on map'));
    await _waitFor(tester, find.text('Submit Request'));
    await _back(tester);
    await _settle(tester);

    final repair = find.textContaining('RD-');
    if (repair.evaluate().isNotEmpty) {
      await tester.tap(repair.first);
      await _settle(tester);
      expect(find.textContaining('RD-'), findsWidgets);
      await _back(tester);
      await _settle(tester);
    }

    await tester.tap(find.text('Request quotation'));
    await _waitFor(tester, find.text('Submit Quotation Request'));
    expect(find.text('Request quotation'), findsWidgets);
    expect(find.text('Device type'), findsWidgets);
    await _back(tester);
    await _settle(tester);

    await tester.tap(find.text('Service history'));
    await _waitFor(tester, find.text('Service history'));
    await _waitUntil(
      tester,
      () =>
          find.textContaining('RD-').evaluate().isNotEmpty ||
          find.text('No completed visits yet').evaluate().isNotEmpty,
    );
    expect(find.text('Invoice'), findsNothing);
    expect(find.text('Report'), findsNothing);
    final visit = find.textContaining('RD-');
    if (visit.evaluate().isNotEmpty) {
      await tester.tap(visit.first);
      await _waitFor(tester, find.text('Reported issue'));
      expect(find.text('Invoice'), findsNothing);
      await _back(tester);
      await _settle(tester);
    }
    await _back(tester);
    await _settle(tester);

    await _signOut(tester);
    await _signIn(tester, 'technician', seedPassword);
    await _waitFor(tester, find.text('My work'));
    expect(find.textContaining('Role: TECHNICIAN'), findsOneWidget);
    await _waitFor(tester, find.text('Start day'));
    expect(find.text('End day'), findsNothing);
    expect(find.text('My Jobs'), findsOneWidget);
    expect(find.text('My trips'), findsOneWidget);
    expect(find.text('My Appointments'), findsOneWidget);
    expect(find.text('Repair Requests'), findsNothing);
    expect(find.text('Customers'), findsNothing);
    expect(find.text('Staff Management'), findsNothing);

    await tester.tap(find.text('My Jobs'));
    await _waitFor(tester, find.textContaining('From'));
    expect(find.text('My Jobs'), findsWidgets);
    expect(find.textContaining('To'), findsWidgets);
    expect(find.text('Today'), findsNothing);
    expect(find.text('All dates'), findsNothing);

    final techJob = find.textContaining('RD-');
    if (techJob.evaluate().isNotEmpty) {
      await tester.tap(techJob.first);
      await _settle(tester);
      expect(find.text('Cancel Job'), findsNothing);
      // Start Repair and Mark Complete stay unpressed. They are absent when this job is not assigned or not open.
      await _back(tester);
      await _settle(tester);
    }
    await _back(tester);
    await _settle(tester);

    await tester.tap(find.text('My trips'));
    await _waitFor(tester, find.text('My trips'));
    await _back(tester);
    await _settle(tester);

    await tester.tap(find.text('My Appointments'));
    await _waitFor(tester, find.byIcon(Icons.chevron_left));
    await _back(tester);
    await _settle(tester);

    await _signOut(tester);
    await _signIn(tester, 'staff', seedPassword);
    await _waitFor(tester, find.textContaining('Role: STAFF'));
    await _waitFor(tester, find.text('Pending Review'));
    expect(find.text('Needs Info'), findsOneWidget);
    expect(find.text('Active Jobs'), findsOneWidget);
    await _reveal(tester, find.text('Locations'));
    await _reveal(tester, find.text('Attendance'));
    await _reveal(tester, find.text('Jobs'));
    await _reveal(tester, find.text('Appointments'));
    await _reveal(tester, find.text('Customers'));
    await _reveal(tester, find.text('My alerts'));
    expect(find.text('Repair Requests'), findsNothing);

    await _reveal(tester, find.text('Jobs'));
    await tester.tap(find.text('Jobs'));
    await _waitFor(tester, find.textContaining('From'));
    expect(find.text('Jobs'), findsWidgets);
    await _waitFor(tester, find.text('All technicians'));
    expect(find.text('Today'), findsNothing);
    final warning = find.textContaining('still open and older than 5 days');
    expect(warning.evaluate().length, lessThanOrEqualTo(1));
    await _back(tester);
    await _settle(tester);

    await _reveal(tester, find.text('Customers'));
    await tester.tap(find.text('Customers'));
    await _waitFor(tester, find.text('Customers'));
    await _waitFor(tester, find.byType(TextField));
    await tester.enterText(find.byType(TextField), 'Meera Rao');
    await tester.pump(const Duration(milliseconds: 500));
    await _waitFor(tester, find.text('Meera Rao'));
    await _back(tester);
    await _settle(tester);

    await _reveal(tester, find.text('My alerts'));
    await tester.tap(find.text('My alerts'));
    await _waitFor(tester, find.text('Mobile app popup'));
    expect(find.text('My alerts'), findsWidgets);
    await _back(tester);
    await _settle(tester);

    await _signOut(tester);
    await _signIn(tester, 'admin', adminPassword);
    await _waitFor(tester, find.textContaining('Role: ADMIN'));
    await _reveal(tester, find.text('Repair Requests'));
    await _reveal(tester, find.text('My alerts'));
  });
}

Future<void> _ensureSignedOut(WidgetTester tester) async {
  await _waitUntil(
    tester,
    () =>
        find.text('Sign In').evaluate().isNotEmpty ||
        find.byTooltip('Account').evaluate().isNotEmpty,
  );
  // A saved session can replace the login screen after the first frame.
  for (var i = 0; i < 40; i++) {
    await tester.pump(const Duration(milliseconds: 250));
    if (find.byTooltip('Account').evaluate().isNotEmpty) break;
    if (find.byType(TextFormField).evaluate().length >= 2 && i > 12) break;
  }
  if (find.byTooltip('Account').evaluate().isNotEmpty) {
    await _signOut(tester);
  }
  await _waitFor(tester, find.text('Sign In'));
  await _waitUntil(tester, () => find.byType(TextFormField).evaluate().length >= 2);
  expect(find.byType(TextFormField), findsNWidgets(2));
}

Future<void> _signIn(WidgetTester tester, String username, String password) async {
  await _waitFor(tester, find.text('Sign In'));
  await _waitUntil(tester, () => find.byType(TextFormField).evaluate().length >= 2);
  final fields = find.byType(TextFormField);
  expect(fields, findsNWidgets(2));
  await tester.enterText(fields.at(0), username);
  await tester.enterText(fields.at(1), password);
  await tester.tap(find.widgetWithText(FilledButton, 'Sign In'));
  await _settle(tester);
}

Future<void> _back(WidgetTester tester) async {
  await _settle(tester);
  final back = find.byTooltip('Back');
  if (back.evaluate().isNotEmpty) {
    await tester.tap(back.last);
  } else {
    // My Appointments uses the leading button for the previous week, so the
    // Android back action is what leaves that screen.
    await tester.binding.handlePopRoute();
  }
  await _settle(tester);
}

Future<void> _signOut(WidgetTester tester) async {
  await tester.tap(find.byTooltip('Account'));
  await _waitFor(tester, find.text('Sign Out'));
  await tester.tap(find.text('Sign Out'));
  await _settle(tester);
  await _waitFor(tester, find.text('Sign In'));
}

Future<void> _reveal(WidgetTester tester, Finder finder) async {
  if (finder.evaluate().isNotEmpty) return;
  final scrollable = find.byType(Scrollable);
  await _waitFor(tester, scrollable);
  await tester.scrollUntilVisible(finder, 280, scrollable: scrollable.first);
  await tester.pump();
  expect(finder, findsWidgets);
}

Future<void> _waitFor(WidgetTester tester, Finder finder) async {
  await _waitUntil(tester, () => finder.evaluate().isNotEmpty);
  if (finder.evaluate().isEmpty) {
    fail('Timed out waiting for $finder');
  }
}

Future<void> _waitUntil(WidgetTester tester, bool Function() ready) async {
  for (var i = 0; i < 80; i++) {
    await tester.pump(const Duration(milliseconds: 250));
    if (ready()) return;
  }
  fail('Timed out waiting for the screen');
}

Future<void> _settle(WidgetTester tester) async {
  await tester.pump();
  await tester.pump(const Duration(seconds: 2));
}
