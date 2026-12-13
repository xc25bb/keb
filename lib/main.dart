hereimport 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:permission_handler/permission_handler.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProKeyboardApp());
}

class ProKeyboardApp extends StatelessWidget {
  const ProKeyboardApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      title: 'كيبورد الاحتراف',
      theme: ThemeData(
        useMaterial3: true,
        colorSchemeSeed: const Color(0xFF0288D1),
        fontFamily: 'sans-serif',
      ),
      home: const HomeScreen(),
    );
  }
}

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  static const platform = MethodChannel('com.pro.keyboard/settings');
  final FlutterLocalNotificationsPlugin _notifications = FlutterLocalNotificationsPlugin();

  int _selectedTheme = 0; // 0: أزرق سماوي, 1: داكن ليلي, 2: ذهبي ملكي
  bool _vibrateOnKey = true;
  bool _showNumberRow = true;
  bool _clipboardEnabled = true;

  @override
  void initState() {
    super.initState();
    _initNotifications();
    _loadSettings();
  }

  Future<void> _initNotifications() async {
    const androidInit = AndroidInitializationSettings('@mipmap/ic_launcher');
    await _notifications.initialize(const InitializationSettings(android: androidInit));
  }

  Future<void> _loadSettings() async {
    final prefs = await SharedPreferences.getInstance();
    setState(() {
      _selectedTheme = prefs.getInt('kb_theme') ?? 0;
      _vibrateOnKey = prefs.getBool('kb_vibrate') ?? true;
      _showNumberRow = prefs.getBool('kb_numbers') ?? true;
      _clipboardEnabled = prefs.getBool('kb_clipboard') ?? true;
    });
  }

  Future<void> _saveSettings() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setInt('kb_theme', _selectedTheme);
    await prefs.setBool('kb_vibrate', _vibrateOnKey);
    await prefs.setBool('kb_numbers', _showNumberRow);
    await prefs.setBool('kb_clipboard', _clipboardEnabled);
    try {
      await platform.invokeMethod('reloadSettings');
    } catch (_) {}
  }

  Future<void> _requestPermissions() async {
    await Permission.notification.request();
    if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('تم التحقق من أذونات الإشعارات والنظام')),
      );
    }
  }

  Future<void> _sendTestNotification() async {
    const androidDetails = AndroidNotificationDetails(
      'kb_channel',
      'تنبيهات الكيبورد',
      importance: Importance.high,
      priority: Priority.high,
    );
    await _notifications.show(
      1,
      'كيبورد الاحتراف جاهز',
      'الحافظة الذكية والثيم المخصص يعملان الآن بنجاح.',
      const NotificationDetails(android: androidDetails),
    );
  }

  Future<void> _openInputSettings() async {
    try {
      await platform.invokeMethod('openInputMethodSettings');
    } catch (_) {}
  }

  Future<void> _openInputPicker() async {
    try {
      await platform.invokeMethod('openInputMethodPicker');
    } catch (_) {}
  }

  @override
  Widget build(BuildContext context) {
    return Directionality(
      textDirection: TextDirection.rtl,
      child: Scaffold(
        backgroundColor: const Color(0xFFF4F8FB),
        appBar: AppBar(
          title: const Text('لوحة المفاتيح الاحترافية', style: TextStyle(fontWeight: FontWeight.bold)),
          centerTitle: true,
          backgroundColor: const Color(0xFF0288D1),
          foregroundColor: Colors.white,
        ),
        body: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            _buildActivationCard(),
            const SizedBox(height: 16),
            _buildThemesCard(),
            const SizedBox(height: 16),
            _buildSettingsCard(),
            const SizedBox(height: 16),
            _buildPermissionsAndNotificationsCard(),
          ],
        ),
      ),
    );
  }

  Widget _buildActivationCard() {
    return Card(
      elevation: 2,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('خطوات التفعيل السريع', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            ElevatedButton.icon(
              onPressed: _openInputSettings,
              icon: const Icon(Icons.settings),
              label: const Text('1. تفعيل الكيبورد من إعدادات النظام'),
              style: ElevatedButton.styleFrom(minimumSize: const Size(double.infinity, 48)),
            ),
            const SizedBox(height: 8),
            FilledButton.icon(
              onPressed: _openInputPicker,
              icon: const Icon(Icons.keyboard),
              label: const Text('2. اختيار الكيبورد كافتراضي'),
              style: FilledButton.styleFrom(minimumSize: const Size(double.infinity, 48)),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildThemesCard() {
    final themes = [
      {'name': 'سماوي ناصع', 'color': const Color(0xFF0288D1)},
      {'name': 'ليلي داكن', 'color': const Color(0xFF1E1E2C)},
      {'name': 'ذهبي ملكي', 'color': const Color(0xFFB8860B)},
    ];

    return Card(
      elevation: 2,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('ثيمات لوحة المفاتيح', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceAround,
              children: List.generate(themes.length, (index) {
                final isSelected = _selectedTheme == index;
                return GestureDetector(
                  onTap: () {
                    setState(() => _selectedTheme = index);
                    _saveSettings();
                  },
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                    decoration: BoxDecoration(
                      color: themes[index]['color'] as Color,
                      borderRadius: BorderRadius.circular(12),
                      border: isSelected ? Border.all(color: Colors.greenAccent, width: 3) : null,
                    ),
                    child: Text(
                      themes[index]['name'] as String,
                      style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold),
                    ),
                  ),
                );
              }),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildSettingsCard() {
    return Card(
      elevation: 2,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: Column(
        children: [
          SwitchListTile(
            title: const Text('اهتزاز عند الضغط على الأزرار'),
            value: _vibrateOnKey,
            onChanged: (val) {
              setState(() => _vibrateOnKey = val);
              _saveSettings();
            },
          ),
          SwitchListTile(
            title: const Text('إظهار صف الأرقام العلوي'),
            value: _showNumberRow,
            onChanged: (val) {
              setState(() => _showNumberRow = val);
              _saveSettings();
            },
          ),
          SwitchListTile(
            title: const Text('تفعيل الحافظة الذكية التلقائية'),
            value: _clipboardEnabled,
            onChanged: (val) {
              setState(() => _clipboardEnabled = val);
              _saveSettings();
            },
          ),
        ],
      ),
    );
  }

  Widget _buildPermissionsAndNotificationsCard() {
    return Card(
      elevation: 2,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          children: [
            OutlinedButton.icon(
              onPressed: _requestPermissions,
              icon: const Icon(Icons.security),
              label: const Text('منح أذونات النظام والإشعارات'),
              style: OutlinedButton.styleFrom(minimumSize: const Size(double.infinity, 46)),
            ),
            const SizedBox(height: 8),
            OutlinedButton.icon(
              onPressed: _sendTestNotification,
              icon: const Icon(Icons.notifications_active),
              label: const Text('تجربة إشعار حالة الحافظة'),
              style: OutlinedButton.styleFrom(minimumSize: const Size(double.infinity, 46)),
            ),
          ],
        ),
      ),
    );
  }
}
