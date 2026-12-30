package com.mochyy.mochymusic.widget.studio

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

abstract class StudioProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = refresh(context)
    override fun onDeleted(context: Context, ids: IntArray) = refresh(context)
    override fun onDisabled(context: Context) = refresh(context)

    private fun refresh(context: Context) {
        val pending = goAsync()
        WidgetHub.discover(context.applicationContext) { pending?.finish() }
    }
}

class W01 : StudioProvider()
class W02 : StudioProvider()
class W03 : StudioProvider()
class W04 : StudioProvider()
class W05 : StudioProvider()
class W06 : StudioProvider()
class W07 : StudioProvider()
class W08 : StudioProvider()
class W09 : StudioProvider()
class W10 : StudioProvider()
class W11A : StudioProvider()
class W11B : StudioProvider()
class W11C : StudioProvider()
class W11D : StudioProvider()
class W12 : StudioProvider()
class W13 : StudioProvider()

internal val providers = mapOf(
    Design.W01 to W01::class.java,
    Design.W02 to W02::class.java,
    Design.W03 to W03::class.java,
    Design.W04 to W04::class.java,
    Design.W05 to W05::class.java,
    Design.W06 to W06::class.java,
    Design.W07 to W07::class.java,
    Design.W08 to W08::class.java,
    Design.W09 to W09::class.java,
    Design.W10 to W10::class.java,
    Design.W11A to W11A::class.java,
    Design.W11B to W11B::class.java,
    Design.W11C to W11C::class.java,
    Design.W11D to W11D::class.java,
    Design.W12 to W12::class.java,
    Design.W13 to W13::class.java,
)
