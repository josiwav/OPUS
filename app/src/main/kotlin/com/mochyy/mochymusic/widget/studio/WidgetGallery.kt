package com.mochyy.mochymusic.widget.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import com.mochyy.mochymusic.ui.component.ReadableAccent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.audiolab.LabBackButton
import com.mochyy.mochymusic.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun WidgetGallery(close: () -> Unit) {
    val context = LocalContext.current
    val mgr = remember(context) { AppWidgetManager.getInstance(context) }
    val pin = Build.VERSION.SDK_INT>=26 && mgr.isRequestPinAppWidgetSupported
    val manual = stringResource(R.string.studio_manual)
    var selected by rememberSaveable { mutableStateOf(Design.W01) }
    var format by rememberSaveable { mutableStateOf(Format.ALL) }
    val designs = remember(format) { format.designs }
    DisposableEffect(context) {
        WidgetHub.gallery(context,true)
        onDispose { WidgetHub.gallery(context,false) }
    }
    val frame by WidgetHub.current.collectAsState()
    val logo = remember { WidgetHub.logo(context) }
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        Column(Modifier.fillMaxSize().background(OpusBackground).safeDrawingPadding().padding(horizontal=16.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max=840.dp).fillMaxWidth().heightIn(min=66.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                LabBackButton(onBack=close)
                Text(stringResource(R.string.opus_widgets),fontSize=30.sp,fontWeight=FontWeight.Bold,color=OpusForeground)
            }
            Row(Modifier.widthIn(max=840.dp).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Format.entries.forEach { item ->
                    val label = when (item) {
                        Format.ALL -> stringResource(R.string.filter_all)
                        Format.SQUARE -> "2×2"
                        Format.WIDE -> "4×2"
                    }
                    FilterChip(
                        selected = item == format,
                        onClick = {
                            format = item
                            if (selected !in item.designs) selected = item.designs.first()
                        },
                        label = { Text(label, fontWeight=FontWeight.SemiBold) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = OpusPanel, labelColor = OpusForeground,
                            selectedContainerColor = OpusAccent, selectedLabelColor = OpusBackground,
                        ),
                    )
                }
            }
            LazyVerticalGrid(state=key(format) { rememberLazyGridState() },columns=GridCells.Adaptive(158.dp),
                modifier=Modifier.weight(1f).widthIn(max=840.dp),
                horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),
                contentPadding=PaddingValues(vertical=8.dp)) {
                items(designs,key={ it.name },span={ design ->
                    GridItemSpan(if (design.wide) minOf(maxLineSpan,2) else 1)
                }) { design ->
                    val shape = RoundedCornerShape(20.dp)
                    val active = selected == design
                    val visible = frame.forDesign(design)
                    val face by produceState<android.graphics.Bitmap?>(null,design,visible) {
                        value = withContext(Dispatchers.Default) {
                            Painter(design,visible,if(design.wide) 660 else 340,logo).render().bitmap
                        }
                    }
                    Column(Modifier.fillMaxWidth().clip(shape).background(OpusPanel)
                        .then(if(active) Modifier.border(2.dp,ReadableAccent,shape) else Modifier)
                        .selectable(active, role=Role.RadioButton) { selected=design }.padding(12.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().aspectRatio(if (design.wide) 2f else 1f),contentAlignment=Alignment.Center) {
                            face?.let { Image(it.asImageBitmap(),null,Modifier.fillMaxSize()) }
                        }
                        Spacer(Modifier.height(9.dp))
                        Text(design.code + " · " + stringResource(design.titleId),fontSize=14.sp,fontWeight=FontWeight.Medium,color=OpusForeground)
                    }
                }
            }
            if (pin) {
                Button(onClick={
                    val component = ComponentName(context,providers.getValue(selected))
                    val accepted = runCatching { mgr.requestPinAppWidget(component,null,null) }.getOrDefault(false)
                    if (!accepted) Toast.makeText(context,manual,Toast.LENGTH_LONG).show()
                },modifier=Modifier.widthIn(max=520.dp).fillMaxWidth().padding(vertical=10.dp).heightIn(min=52.dp),
                    shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=OpusAccent)) {
                    Text(stringResource(R.string.studio_pin, selected.code),
                        fontWeight=FontWeight.Bold,fontSize=16.sp)
                }
            } else Text(manual,Modifier.padding(vertical=16.dp),color=OpusForeground)
        }
    }
}
