// NavControllerUtils.kt

package com.mochyy.mochymusic.ui.utils

import androidx.navigation.NavController
import com.mochyy.mochymusic.ui.screens.Screens

fun NavController.backToMain() {
    val stack = currentBackStack.value
    val currentRoute = stack.lastOrNull()?.destination?.route ?: return
    val mainRoutes = Screens.MainScreens.map { it.route }
    if (currentRoute in mainRoutes) return
    val target = stack.lastOrNull { it.destination.route in mainRoutes }?.destination?.route ?: return

    // One pop keeps the current tab and leaves its root in the stack.
    popBackStack(target, inclusive = false)
}
