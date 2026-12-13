import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:permission_handler/permission_handler.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProKeyboardApp());
}

class ProKeyboardApp extends StatelessWidget {
  const ProKeyboardApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      title: 'كيبورد خفيف',
      theme: ThemeData(
        useMaterial3: true,
        colorSchemeSeed: const Color(0xFF0288D1),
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

  int _selectedTheme = 0;
  bool _vibrateOnKey = true;
  bool _showNumberRow = true;
  bool _clipboardEnabled = true;

  @override
  void initState() {
    super.initState();
    _loadSettings();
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
        const SnackBar(content: Text('تم التحقق من الأذونات')),
      );
    }
  }

  Future<void> _invoke(String method) async {
    try {
      await platform.invokeMethod(method);
    } catch (_) {}
  }

  @override
  Widget build(BuildContext context) {
    return Directionality(
      textDirection: TextDirection.rtl,
      child: Scaffold(
        appBar: AppBar(
          title: const Text('لوحة المفاتيح الخفيفة'),
          centerTitle: true,
        ),
        body: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Card(
              child: Padding(
                padding: const EdgeInsets.all(14),
                child: Column(
                  children: [
                    ElevatedButton.icon(
                      onPressed: () => _invoke('openInputMethodSettings'),
                      icon: const Icon(Icons.settings),
                      label: const Text('1. تفعيل الكيبورد من إعدادات النظام'),
                      style: ElevatedButton.styleFrom(minimumSize: const Size(double.infinity, 46)),
                    ),
                    const SizedBox(height: 8),
                    FilledButton.icon(
                      onPressed: () => _invoke('openInputMethodPicker'),
                      icon: const Icon(Icons.keyboard),
                      label: const Text('2. اختيار الكيبورد كافتراضي'),
                      style: FilledButton.styleFrom(minimumSize: const Size(double.infinity, 46)),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 12),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(14),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: [
                    _themeChip(0, 'سماوي', const Color(0xFF0288D1)),
                    _themeChip(1, 'ليلي', const Color(0xFF1E1E2C)),
                    _themeChip(2, 'ذهبي', const Color(0xFFB8860B)),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 12),
            Card(
              child: Column(
                children: [
                  SwitchListTile(
                    title: const Text('اهتزاز الأزرار'),
                    value: _vibrateOnKey,
                    onChanged: (v) {
                      setState(() => _vibrateOnKey = v);
                      _saveSettings();
                    },
                  ),
                  SwitchListTile(
                    title: const Text('صف الأرقام العلوي'),
                    value: _showNumberRow,
                    onChanged: (v) {
                      setState(() => _showNumberRow = v);
                      _saveSettings();
                    },
                  ),
                  SwitchListTile(
                    title: const Text('حفظ الحافظة تلقائياً'),
                    value: _clipboardEnabled,
                    onChanged: (v) {
                      setState(() => _clipboardEnabled = v);
                      _saveSettings();
                    },
                  ),
                  ListTile(
                    leading: const Icon(Icons.security),
                    title: const Text('طلب أذونات النظام'),
                    onTap: _requestPermissions,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _themeChip(int index, String label, Color color) {
    final selected = _selectedTheme == index;
    return GestureDetector(
      onTap: () {
        setState(() => _selectedTheme = index);
        _saveSettings();
      },
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        decoration: BoxDecoration(
          color: color,
          borderRadius: BorderRadius.circular(10),
          border: selected ? Border.all(color: Colors.greenAccent, width: 3) : null,
        ),
        child: Text(label, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
      ),
    );
  }
}
