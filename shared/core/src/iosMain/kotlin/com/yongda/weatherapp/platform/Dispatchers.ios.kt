package com.yongda.weatherapp.platform

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

// iOS/Native 没有公开的 Dispatchers.IO；NSUserDefaults 的 I/O 很轻，用 Default 即可
actual val ioDispatcher: CoroutineDispatcher = Dispatchers.Default
