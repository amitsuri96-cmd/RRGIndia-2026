package com.rrgindia.app.widget

import android.content.Context
import com.rrgindia.app.data.WidgetSectorItem
import com.rrgindia.app.data.WidgetStateStore

class ImprovingSectorsWidgetProvider : BaseSectorListWidgetProvider() {
    override val title: String = "IMPROVING SECTORS"
    override val accentColor: Int = 0xFF2962FF.toInt()
    override fun selectItems(context: Context): List<WidgetSectorItem> =
        WidgetStateStore.load(context).improving
}
