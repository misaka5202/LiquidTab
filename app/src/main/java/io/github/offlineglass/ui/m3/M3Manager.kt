package io.github.offlineglass.ui.m3

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.offlineglass.BuildConfig
import io.github.offlineglass.config.ColorMode
import io.github.offlineglass.config.GlassConfig
import io.github.offlineglass.config.ManagerLanguage
import io.github.offlineglass.config.ManagerSettings
import io.github.offlineglass.ui.UiActions
import io.github.offlineglass.ui.managerMaterialIndex
import io.github.offlineglass.ui.selectManagerMaterial

/**
 * Material 3 manager surface. Only the optical parameters survive from the
 * legacy managers: every screen here is plain M3 so the module keeps working
 * on devices without MIUIX or vendor blur support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun M3Root(settings: ManagerSettings, actions: UiActions) {
    val dark = when (settings.colorMode) {
        ColorMode.SYSTEM -> isSystemInDarkTheme()
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    var page by rememberSaveable { mutableStateOf(M3Page.HOME.name) }
    var detailPackage by rememberSaveable { mutableStateOf("") }
    val detail = detailPackage.ifEmpty { null }
    val current = M3Page.entries.firstOrNull { it.name == page } ?: M3Page.HOME

    MaterialTheme(colorScheme = colors) {
        if (detail != null) {
            M3AppDetail(
                settings = settings,
                packageName = detail,
                actions = actions,
                onBack = { detailPackage = "" },
            )
        } else {
            val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            Scaffold(
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    LargeTopAppBar(
                        title = {
                            Column {
                                Text(current.title, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "LiquidTab ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { actions.applyChanges() }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "应用更改")
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                },
                bottomBar = {
                    NavigationBar {
                        M3Page.entries.forEach { item ->
                            NavigationBarItem(
                                selected = current == item,
                                onClick = { page = item.name },
                                icon = { Icon(item.icon, contentDescription = item.title) },
                                label = { Text(item.title) },
                            )
                        }
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (current) {
                        M3Page.HOME -> M3Home(settings, actions)
                        M3Page.APPS -> M3Apps(settings, actions) { detailPackage = it }
                        M3Page.SETTINGS -> M3Settings(settings, actions)
                    }
                }
            }
        }
    }
}

private enum class M3Page(val title: String, val icon: ImageVector) {
    HOME("概览", Icons.Filled.Home),
    APPS("应用", Icons.Filled.Apps),
    SETTINGS("设置", Icons.Filled.Settings),
}

// ---------------------------------------------------------------- home

@Composable
private fun M3Home(settings: ManagerSettings, actions: UiActions) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            M3Card("当前材质") {
                val enabled = settings.liquidGlassEnabled || settings.solidBarEnabled
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (enabled) materialLabel(settings) else "已关闭",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (enabled) "底栏与页面材质实时生效" else "底栏保持系统原生外观",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { on ->
                            if (on) actions.setLiquidGlassEnabled(true) else actions.setSolidBarEnabled(true)
                        },
                    )
                }
            }
        }

        item {
            M3Card("材质选择") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Choice("纯色", settings.managerMaterialIndex == 0) { actions.selectManagerMaterial(0) }
                    M3Choice("磨砂", settings.managerMaterialIndex == 1) { actions.selectManagerMaterial(1) }
                    M3Choice("液态", settings.managerMaterialIndex >= 2) { actions.selectManagerMaterial(2) }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    when (settings.managerMaterialIndex) {
                        0 -> "不透明底栏，兼容性最好"
                        1 -> "背景模糊，需要目标应用支持渲染模糊"
                        else -> "液态玻璃加折射，视觉最重"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            M3Card("外观") {
                M3SwitchRow(
                    title = "动态取色",
                    summary = "跟随系统壁纸取色",
                    checked = settings.dynamicColor,
                    onCheckedChange = actions.setDynamicColor,
                )
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text("深色模式", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Choice("跟随", settings.colorMode == ColorMode.SYSTEM) { actions.setColorMode(ColorMode.SYSTEM) }
                    M3Choice("浅色", settings.colorMode == ColorMode.LIGHT) { actions.setColorMode(ColorMode.LIGHT) }
                    M3Choice("深色", settings.colorMode == ColorMode.DARK) { actions.setColorMode(ColorMode.DARK) }
                }
            }
        }

        item {
            M3Card("已接管应用") {
                val installed = settings.installedPackages.size
                val enabledCount = settings.installedPackages.count { settings.appEnabled[it] ?: true }
                Text("$enabledCount / $installed 个应用启用", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    settings.installedPackages.sorted().joinToString("  ·  ").ifEmpty { "未检测到受支持的应用" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            M3Card("支持版本") {
                M3InfoRow("网易云音乐", "9.0.40")
                M3InfoRow("YouTube", "20.14.43")
                M3InfoRow("模块版本", BuildConfig.VERSION_NAME)
            }
        }
    }
}

private fun materialLabel(settings: ManagerSettings): String = when {
    settings.managerMaterialIndex == 0 -> "纯色底栏"
    settings.managerMaterialIndex == 1 -> "磨砂玻璃"
    settings.glass.glassmioEnabled -> "液态玻璃（glasmio）"
    settings.managerMaterialIndex >= 2 -> "液态玻璃"
    else -> "已关闭"
}

// ---------------------------------------------------------------- apps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun M3Apps(settings: ManagerSettings, actions: UiActions, onOpen: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val packages = remember(settings.installedPackages, query) {
        settings.installedPackages.sorted().filter {
            query.isBlank() || it.contains(query, ignoreCase = true) ||
                (settings.installedVersions[it] ?: "").contains(query)
        }
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("搜索包名或版本") },
            shape = RoundedCornerShape(20.dp),
        )
        if (packages.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("没有匹配的应用", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(packages, key = { it }) { pkg ->
                    Card(
                        onClick = { onOpen(pkg) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(pkg.substringAfterLast('.'), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    buildString {
                                        append(pkg)
                                        settings.installedVersions[pkg]?.let { append("  ·  ").append(it) }
                                        if (settings.appOverrides.contains(pkg)) append("  ·  已覆盖")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                checked = settings.appEnabled[pkg] ?: true,
                                onCheckedChange = { actions.setAppEnabled(pkg, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- app detail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun M3AppDetail(
    settings: ManagerSettings,
    packageName: String,
    actions: UiActions,
    onBack: () -> Unit,
) {
    val overridden = settings.appOverrides.contains(packageName)
    val config = settings.appConfigs[packageName] ?: settings.glass
    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(packageName.substringAfterLast('.'), fontWeight = FontWeight.SemiBold)
                        Text(
                            packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (overridden) {
                        TextButton(onClick = { actions.clearAppConfig(packageName) }) { Text("清除覆盖") }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            M3Card("应用开关") {
                M3SwitchRow(
                    title = "接管此应用",
                    summary = if (overridden) "当前使用独立配置" else "沿用全局材质",
                    checked = settings.appEnabled[packageName] ?: true,
                    onCheckedChange = { actions.setAppEnabled(packageName, it) },
                )
            }
            M3Card("光学参数") {
                GlassSliders(
                    config = config,
                    commit = { actions.setAppConfig(packageName, it) },
                    preview = {},
                )
            }
            TextButton(onClick = { actions.applyChanges() }, modifier = Modifier.fillMaxWidth()) {
                Text("应用更改")
            }
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
private fun M3Settings(settings: ManagerSettings, actions: UiActions) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            M3Card("全局光学参数") {
                GlassSliders(
                    config = settings.glass,
                    commit = { actions.setGlassConfig(it) },
                    preview = { actions.previewGlassConfig(it) },
                )
            }
        }
        item {
            M3Card("语言") {
                ManagerLanguage.entries.forEach { language ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(language.menuLabel, modifier = Modifier.weight(1f))
                        RadioButton(
                            selected = settings.language == language,
                            onClick = { actions.setLanguage(language) },
                        )
                    }
                }
            }
        }
        item {
            M3Card("关于") {
                M3InfoRow("版本", BuildConfig.VERSION_NAME)
                M3InfoRow("包名", BuildConfig.APPLICATION_ID)
                M3InfoRow("上游", "big-dictator/LiquidTab")
                Spacer(Modifier.height(8.dp))
                Text(
                    "界面已替换为 Material 3 实现，不再依赖 MIUIX 组件；光学参数与 hook 层共用同一份配置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            M3Card("操作") {
                TextButton(onClick = { actions.applyChanges() }) { Text("应用更改并重启管理器") }
            }
        }
    }
}

// ---------------------------------------------------------------- controls

@Composable
private fun GlassSliders(
    config: GlassConfig,
    commit: (GlassConfig) -> Unit,
    preview: (GlassConfig) -> Unit,
) {
    var local by remember(config) { mutableStateOf(config) }
    M3Slider(
        title = "背景模糊",
        value = local.blurRadius,
        range = 0f..40f,
        suffix = " dp",
        onChange = { value -> local = local.copy(blurRadius = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "液态模糊半径",
        value = local.glasmioBlurRadius,
        range = 0f..GlassConfig.MAX_GLASMIO_BLUR_RADIUS,
        suffix = " dp",
        onChange = { value -> local = local.copy(glasmioBlurRadius = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "雾状扩散填充",
        value = local.glasmioDiffusionFill,
        range = 0f..GlassConfig.MAX_GLASMIO_DIFFUSION_FILL,
        suffix = "%",
        onChange = { value -> local = local.copy(glasmioDiffusionFill = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "混色权重",
        value = local.glasmioBlendWeight,
        range = 0f..100f,
        suffix = "%",
        onChange = { value -> local = local.copy(glasmioBlendWeight = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "玻璃底色透明度",
        value = local.glasmioTransparency,
        range = 0f..100f,
        suffix = "%",
        onChange = { value -> local = local.copy(glasmioTransparency = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "深色压制",
        value = local.glasmioDarkRollOff,
        range = 0f..100f,
        suffix = "%",
        onChange = { value -> local = local.copy(glasmioDarkRollOff = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "圆角百分比",
        value = local.cornerRadiusPercent,
        range = 0f..100f,
        suffix = "%",
        onChange = { value -> local = local.copy(cornerRadiusPercent = value); preview(local) },
        onFinish = { commit(local) },
    )
    M3Slider(
        title = "图标缩放",
        value = local.iconScale,
        range = 0.6f..1.4f,
        suffix = "x",
        onChange = { value -> local = local.copy(iconScale = value); preview(local) },
        onFinish = { commit(local) },
    )
}

@Composable
private fun M3Slider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(
                "%.1f%s".format(value, suffix),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = onChange,
            onValueChangeFinished = onFinish,
            valueRange = range,
        )
    }
}

@Composable
private fun M3Card(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun M3SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun M3Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun M3InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
