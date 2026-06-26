package com.yongda.weatherapp.platform

import kotlinx.coroutines.CoroutineDispatcher

/** 适合磁盘/网络等阻塞 I/O 的调度器。commonMain 无 Dispatchers.IO，故按平台注入。 */
expect val ioDispatcher: CoroutineDispatcher
