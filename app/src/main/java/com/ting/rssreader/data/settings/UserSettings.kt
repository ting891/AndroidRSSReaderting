package com.ting.rssreader.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 本地「个人账户」与外观偏好：
 * 不做后端登录，昵称和主题都落在 SharedPreferences，卸载即清除，符合课程设计里
 * 「无服务端、数据本地持久化」的定位。
 */
class UserSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _nickname = MutableStateFlow(
        prefs.getString(KEY_NICKNAME, DEFAULT_NICKNAME) ?: DEFAULT_NICKNAME
    )
    val nickname: StateFlow<String> = _nickname.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.getInt(KEY_THEME, THEME_SYSTEM))
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()

    /** 正文字号（sp），详情页与「我的」页共用，改一次处处生效 */
    private val _bodySize = MutableStateFlow(prefs.getInt(KEY_BODY_SIZE, DEFAULT_BODY_SIZE))
    val bodySize: StateFlow<Int> = _bodySize.asStateFlow()

    fun setNickname(value: String) {
        val clean = value.trim().ifBlank { DEFAULT_NICKNAME }.take(12)
        prefs.edit().putString(KEY_NICKNAME, clean).apply()
        _nickname.value = clean
    }

    fun setThemeMode(mode: Int) {
        prefs.edit().putInt(KEY_THEME, mode).apply()
        _themeMode.value = mode
    }

    fun setBodySize(size: Int) {
        val clean = size.coerceIn(MIN_BODY_SIZE, MAX_BODY_SIZE)
        prefs.edit().putInt(KEY_BODY_SIZE, clean).apply()
        _bodySize.value = clean
    }

    companion object {
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2

        const val DEFAULT_NICKNAME = "肖婷"

        const val DEFAULT_BODY_SIZE = 17
        const val MIN_BODY_SIZE = 13
        const val MAX_BODY_SIZE = 24

        private const val FILE_NAME = "user_settings"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_BODY_SIZE = "body_size"
    }
}
