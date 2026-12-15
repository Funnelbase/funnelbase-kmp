package com.funnelbase.demo.trading

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** The shared UI as the view controller the Swift app shows (iosApp/TradeDemoApp.swift). */
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
