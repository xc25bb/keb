package com.pro.keyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat

internal fun MainActivity.typingPage(body: LinearLayout) {
    group(body).apply {
        toggle(R.drawable.ic_check, "اقتراح الكلمات", "suggest")
        toggle(R.drawable.ic_emoji, "اقتراح الإيموجي", "emojiSuggest")
        toggle(R.drawable.ic_check, "تصحيح إملائي عربي", "spell")
        toggle(R.drawable.ic_lock, "إيقاف حفظ المنسوخ تلقائياً", "clipLock", false)
        toggle(R.drawable.ic_eye, "وضع التخفي (لا يتعلم ولا يحفظ)", "incognito", false)
        toggle(R.drawable.ic_shift, "حرف كبير أول الجملة", "autoCaps", false)
        toggle(R.drawable.ic_space, "مسافتان تضعان نقطة", "doubleSpace")
        toggle(R.drawable.ic_enter, "ضبط المسافة مع الترقيم", "autoSpace", false)
        toggle(R.drawable.ic_size, "ناتج العمليات الحسابية", "calc")
    }
}
