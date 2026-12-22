package com.example

import com.example.webview.AutoConfig
import com.example.webview.DeviceProfiler
import com.example.webview.GameAutoPilot
import com.example.webview.GameScriptInjector
import com.example.webview.VnResetSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AutoPilotAndOptTest {

    private fun vnEpochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+07:00"))
        cal.set(Calendar.MILLISECOND, 0)
        cal.set(year, month - 1, day, hour, minute, second)
        return cal.timeInMillis
    }

    @Test
    fun vnResetSchedule_switchesDayExactlyAt000001Gmt7() {
        val beforeReset235959 = vnEpochMillis(2026, 5, 10, 23, 59, 59)
        val atMidnight000000 = vnEpochMillis(2026, 5, 11, 0, 0, 0)
        val atReset000001 = vnEpochMillis(2026, 5, 11, 0, 0, 1)
        val afterReset000002 = vnEpochMillis(2026, 5, 11, 0, 0, 2)

        assertEquals(
            VnResetSchedule.vnGameDayId(beforeReset235959),
            VnResetSchedule.vnGameDayId(atMidnight000000)
        )
        assertNotEquals(
            VnResetSchedule.vnGameDayId(atMidnight000000),
            VnResetSchedule.vnGameDayId(atReset000001)
        )
        assertEquals(
            VnResetSchedule.vnGameDayId(atReset000001),
            VnResetSchedule.vnGameDayId(afterReset000002)
        )
        assertEquals(1_000L, VnResetSchedule.millisUntilNextReset(atMidnight000000))
        assertEquals(86_400_000L, VnResetSchedule.millisUntilNextReset(atReset000001))

        assertNotEquals(
            VnResetSchedule.vnCalendarDayId(beforeReset235959),
            VnResetSchedule.vnCalendarDayId(atMidnight000000)
        )
        assertEquals(
            VnResetSchedule.vnCalendarDayId(atMidnight000000),
            VnResetSchedule.vnCalendarDayId(atReset000001)
        )
        assertEquals(1_000L, VnResetSchedule.millisUntilMidnight000000(beforeReset235959))
        assertEquals(86_400_000L, VnResetSchedule.millisUntilMidnight000000(atMidnight000000))
    }

    @Test
    fun deviceProfiler_detectsLdPlayerAndPhysicalDevicesAccurately() {
        assertTrue(
            DeviceProfiler.detectEmulator(
                fingerprint = "LDPlayer/aosp/ldplayer:9",
                model = "SM-G977N",
                manufacturer = "samsung",
                brand = "samsung",
                device = "ldplayer",
                product = "ldplayer",
                hardware = "ttvm",
                abis = listOf("x86_64", "x86", "arm64-v8a")
            )
        )
        assertTrue(
            DeviceProfiler.detectEmulator(
                fingerprint = "generic/vbox86p",
                model = "Asus",
                manufacturer = "Asus",
                brand = "generic",
                device = "generic",
                product = "vbox86p",
                hardware = "vbox86",
                abis = listOf("x86")
            )
        )
        assertTrue(
            DeviceProfiler.detectEmulator(
                fingerprint = "Netease/cancro/cancro:12",
                model = "MuMu",
                manufacturer = "Netease",
                brand = "Netease",
                device = "cancro",
                product = "mumu",
                hardware = "nemud",
                abis = listOf("x86_64", "arm64-v8a")
            )
        )
        assertFalse(
            DeviceProfiler.detectEmulator(
                fingerprint = "RedMagic/NX729J/NX729J:14",
                model = "NX729J",
                manufacturer = "nubia",
                brand = "nubia",
                device = "NX729J",
                product = "NX729J",
                hardware = "qcom",
                abis = listOf("arm64-v8a", "armeabi-v7a")
            )
        )
        assertTrue(
            DeviceProfiler.detectCloudPhone(
                fingerprint = "Redfinger/aosp/rk3588:12",
                model = "Redfinger-V10",
                manufacturer = "Redfinger",
                brand = "redfinger",
                device = "vsoc",
                product = "redfinger",
                hardware = "virtio"
            )
        )
        assertFalse(
            DeviceProfiler.detectCloudPhone(
                fingerprint = "RedMagic/NX729J/NX729J:14",
                model = "NX729J",
                manufacturer = "nubia",
                brand = "nubia",
                device = "NX729J",
                product = "NX729J",
                hardware = "qcom"
            )
        )
    }

    @Test
    fun deviceOptimizationProfiles_separateMobileCloudPhoneAndEmulatorSpecsSafely() {
        try {
            DeviceProfiler.setSelectedMode(com.example.webview.DeviceOptimizationMode.MOBILE_TABLET)
            val mobSpec = DeviceProfiler.currentSpec()
            assertFalse(DeviceProfiler.isEmulator)
            assertFalse(DeviceProfiler.isCloudPhone)
            assertFalse(DeviceProfiler.isVirtualEnvironment)
            assertEquals(3, mobSpec.autoFpsThresholdTabCount)
            assertEquals(1350L, mobSpec.tabStaggerMs)
            assertEquals(180L, mobSpec.autoPilotStaggerMs)
            assertEquals(22_000L, mobSpec.autoPilotTickMs)
            assertTrue(mobSpec.allowBatterySleepHints)
            assertEquals(60, mobSpec.recommendedFpsForTabCount(2))
            assertEquals(30, mobSpec.recommendedFpsForTabCount(3))

            DeviceProfiler.setSelectedMode(com.example.webview.DeviceOptimizationMode.CLOUD_PHONE)
            val cloudSpec = DeviceProfiler.currentSpec()
            assertFalse(DeviceProfiler.isEmulator)
            assertTrue(DeviceProfiler.isCloudPhone)
            assertTrue(DeviceProfiler.isVirtualEnvironment)
            assertEquals(5, cloudSpec.autoFpsThresholdTabCount)
            assertEquals(18_000L, cloudSpec.gcTickMs)
            assertEquals(320L, cloudSpec.autoPilotStaggerMs)
            assertEquals(26_000L, cloudSpec.autoPilotTickMs)
            assertFalse(cloudSpec.allowBatterySleepHints)
            assertEquals(60, cloudSpec.recommendedFpsForTabCount(4))
            assertEquals(30, cloudSpec.recommendedFpsForTabCount(5))

            DeviceProfiler.setSelectedMode(com.example.webview.DeviceOptimizationMode.EMULATOR)
            val emuSpec = DeviceProfiler.currentSpec()
            assertTrue(DeviceProfiler.isEmulator)
            assertFalse(DeviceProfiler.isCloudPhone)
            assertTrue(DeviceProfiler.isVirtualEnvironment)
            assertEquals(2, emuSpec.autoFpsThresholdTabCount)
            assertEquals(1800L, emuSpec.tabStaggerMs)
            assertEquals(350L, emuSpec.autoPilotStaggerMs)
            assertEquals(28_000L, emuSpec.autoPilotTickMs)
            assertFalse(emuSpec.allowBatterySleepHints)
            assertEquals(30, emuSpec.recommendedFpsForTabCount(1))
            assertEquals(30, emuSpec.recommendedFpsForTabCount(2))

            val cloudScript = GameScriptInjector.buildFpsLimiterScript(60, isEmulator = false, spec = cloudSpec)
            assertTrue(cloudScript.contains("window.__deviceOptProfile = 'cloud_phone'"))
            assertTrue(cloudScript.contains("Math.min(elapsed, 155)"))
            val emuProfileScript = GameScriptInjector.buildFpsLimiterScript(30, isEmulator = true, spec = emuSpec)
            assertTrue(emuProfileScript.contains("window.__deviceOptProfile = 'emulator'"))
            assertTrue(emuProfileScript.contains("Math.min(elapsed, 155)"))
        } finally {
            DeviceProfiler.setSelectedMode(null)
        }
    }

    @Test
    fun blackScreenScript_targetsTuyChonPathAndPreservesInvariants() {
        val script = GameScriptInjector.buildSyncBlackScreenScript(true)
        assertTrue(script.contains("findTuyChonTab"))
        assertTrue(script.contains("tuy chon"))
        assertTrue(script.contains("findHeThongButton"))
        assertTrue(script.contains("findHienThiTab"))
        assertTrue(script.contains("findBlackScreenCheckbox"))
        assertTrue(script.contains("findBlackScreenButton"))
        assertTrue(script.contains("applyBlackScreenControl"))
        assertTrue(script.contains("man hinh den"))
        assertTrue(script.contains("closeModalIfOpenedByUs"))
        assertTrue(script.endsWith("(true);"))
    }

    @Test
    fun fpsLimiterScript_appliesEmulatorGuardAndSleepModeWithoutAudioContext() {
        val emuScript = GameScriptInjector.buildFpsLimiterScript(30, isEmulator = true)
        assertTrue(emuScript.contains("window.__isEmulatorEnv = true"))
        assertTrue(emuScript.contains("__isSleepMode"))
        assertFalse(emuScript.contains("AudioContext"))
        assertFalse(emuScript.contains("initSilentKeepAliveAudio"))
    }

    @Test
    fun autoScript_executesTradeCardFirstAt000000GatesKnbAndFixesConsumables() {
        val cfgJson = """{"on":true,"theGiaoDich":true,"dt":true,"pb":true,"qua":true,"qht":true,"qhtMua":true,"knbMua":1000,"doiNguyenLieu":["Đại Hồng Bao","Hồng Bao"]}"""
        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 2 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        assertFalse(pilot.isEnabled(0))
        assertFalse(pilot.isEnabled(1))
        assertFalse(pilot.isAnyEnabled())
        assertFalse(AutoConfig().theGiaoDich)
        assertTrue(AutoConfig(theGiaoDich = true).theGiaoDich)
        assertFalse(AutoConfig().qht)
        assertFalse(AutoConfig().qhtMua)
        assertTrue(AutoConfig(qht = true, qhtMua = true).qhtMua)
        assertFalse(AutoConfig().thapNeDon)
        assertEquals(AutoConfig.ORBIT_AUTO, AutoConfig().thapNeDonStyle)
        assertEquals(AutoConfig.ORBIT_MELEE, AutoConfig.normalizeOrbitStyle("melee"))
        assertEquals(AutoConfig.ORBIT_RANGED, AutoConfig.normalizeOrbitStyle(" RANGED "))
        assertEquals(AutoConfig.ORBIT_AUTO, AutoConfig.normalizeOrbitStyle("unknown"))

        val script = pilot.buildAutoScript(
            tabIndex = 1,
            cfgJson = cfgJson,
            touchMs = System.currentTimeMillis(),
            immediate = true
        )
        assertTrue(script.contains("var TAB = 1;"))
        assertTrue(script.contains("A.immediate = true"))
        assertTrue(script.contains("[muaTheGiaoDich, 'theGd']"))
        assertTrue(script.contains("[muaKnb, 'knb']"))
        assertTrue(script.contains("onMidnight000000"))
        assertTrue(script.contains("vnTradeDay"))
        assertTrue(script.contains("findTheGiaoDichBuyButton"))
        assertTrue(script.contains("'giao dich'"))
        assertTrue(script.contains("'the giao dich'"))
        assertTrue(script.contains("if (!A.cfg.on || !A.cfg.theGiaoDich) return;"))
        assertTrue(script.contains("if (dayGet('theGd') >= 1) return;"))
        assertTrue(script.contains("suDungVatPhamTieuHao"))
        assertTrue(script.contains("canRunHiddenConsumable"))
        assertTrue(script.contains("isBagSlotOrContentRendered"))
        assertTrue(script.contains("BUFF_SCAN_MAX_MS = 15 * 60000"))
        assertTrue(script.contains("buff_scan_15m"))
        assertTrue(script.contains("scanHudBuffs"))
        assertTrue(script.contains("classifyBuffKind"))
        assertTrue(script.contains("scanAndUseOneFromHiddenBagDom"))
        assertTrue(script.contains("bagConfirmedEmpty"))
        assertTrue(script.contains("moBangKnbKhoa"))
        assertTrue(script.contains("clickKtcSubTab"))
        assertTrue(script.contains("findKtcBuyQtyInput"))
        assertTrue(script.contains("findKtcBuyConfirmButton"))
        assertTrue(script.contains("useOneBottleFromHiddenBagDom"))
        assertTrue(script.contains("buyOneBottleFromHiddenKtcDom"))
        assertTrue(script.contains("queHoaTuu"))
        assertTrue(script.contains("A.cfg.qhtMua"))
        assertTrue(script.contains("n: 1"))
        assertTrue(script.contains("dayAdd('qht', 1)"))
        assertTrue(script.contains("findKnbQtyInput"))
        assertTrue(script.contains("findKnbConfirmButton"))
        assertTrue(script.contains("moBangKnb"))
        assertTrue(script.contains("switchMode"))
        assertTrue(script.contains("prevKey"))
        assertTrue(script.contains("var VER = '" + GameAutoPilot.SCRIPT_VER + "';"))
        assertEquals("vlmauto-112", GameAutoPilot.SCRIPT_VER)
        assertTrue(script.contains("typeof sellUnmatched === 'function'"))
        assertTrue(script.contains("'ctrlBtn'"))
        assertTrue(script.contains("tu dieu khien"))
        assertTrue(script.contains("[data-u=\"quest\"]"))
        assertTrue(script.contains("[data-qt=\"act\"]"))
        assertTrue(script.contains("u20wx"))
        assertTrue(script.contains("var dtProgressed = (dtToday !== A.dtLastToday);"))
        assertTrue(script.contains("(?![a-z])/g"))
        assertFalse(script.contains("\u0008"))
        assertTrue(script.contains("A.bossHkUserBypassSlot !== activeBossSlot"))
        assertTrue(script.contains("detectBossHkState"))
        assertTrue(script.contains("bossHkClearedSet"))
        assertTrue(script.contains("var restoreTargetMode = (forceOnlyTower && !towerDoneBoss)"))
        assertTrue(script.contains("IDLE_COLLAPSE_MS = 45000"))
        assertTrue(script.contains("A._jsPointerActive"))
        assertTrue(script.contains("window.__vlmTouchStamp"))
        assertTrue(script.contains("getCachedInfo"))
        assertTrue(script.contains("A.cool.st_soft_skip"))
        assertTrue(script.contains("var stConApi = !I._fallback"))
        assertTrue(script.contains("hetCount + zeroCount >= 2"))
        assertTrue(script.contains("if (A.cfg.thapNeDon || !I || I._fallback) return;"))
        assertTrue(script.contains("if (!forceOnlyTower && I._fallback)"))
        assertTrue(script.contains("(window.__isAppInBackground && !isTowerOrbitEnabled())"))
        assertTrue(AutoConfig.vlmSwipeAndTapMapScript("Vi sơn đảo").contains("var want = noAcc('Vi sơn đảo');"))
        assertTrue(AutoConfig.vlmSwipeAndTapMapScript("Vi sơn đảo").contains("want = 'vi son dao';"))
        assertTrue(script.contains("orbitTick"))
        assertTrue(script.contains("isInTowerNow"))
        assertTrue(script.contains("isOrbitEligible"))
        assertTrue(script.contains("computeOrbitParams"))
        assertTrue(script.contains("resolveOrbitStyle"))
        assertTrue(script.contains("installArenaCanvasSpy"))
        assertTrue(script.contains("arenaDangerScore"))
        assertTrue(script.contains("dispatchOrbitPointer"))
        assertTrue(script.contains("scheduleNextOrbitTick"))
        assertTrue(script.contains("ensureGameAutoOn"))
        assertTrue(script.contains("findGameAutoButton"))
        assertTrue(script.contains("detectGameAutoState"))
        assertTrue(script.contains("worldRadius"))
        assertTrue(script.contains("rMax"))
        assertTrue(script.contains("thapMainSkill"))
        assertFalse(script.contains("detectMainSkillMeta"))
        assertTrue(script.contains("pauseOrbitMovement"))
        assertTrue(script.contains("ORBIT_MELEE_SKILLS"))
        assertTrue(script.contains("ORBIT_RANGED_SKILLS"))
        assertTrue(script.contains("dat ma do giang"))
        assertTrue(script.contains("vo tuong tram"))
        assertTrue(script.contains("nhan kiem hop nhat"))
        assertTrue(script.contains("phi long tai thien"))
        assertTrue(script.contains("thien ha vo cau"))
        assertTrue(script.contains("truy tinh truc nguyet"))
        assertTrue(script.contains("releaseOrbitKeys"))
        assertTrue(script.contains("ORBIT_KEY_GROUPS"))
        assertTrue(script.contains("ArrowUp"))
        assertTrue(script.contains("ArrowDown"))
        assertTrue(script.contains("ArrowLeft"))
        assertTrue(script.contains("ArrowRight"))
        assertFalse(script.contains("KeyW"))
        assertFalse(script.contains("KeyA"))
        assertFalse(script.contains("KeyS"))
        assertFalse(script.contains("KeyD"))
        assertFalse(script.contains("pulseCanvasOrJoystickOrbit"))
        assertFalse(script.contains("banThua"))
        assertFalse(script.contains("ban thua"))
    }

    @Test
    fun towerMainSkill_filtersBySectAndMatchesStrictlyBySkillNameNotWeapon() {
        assertEquals(23, AutoConfig.ALL_9X_SKILLS.size)
        assertTrue(AutoConfig.ALL_9X_SKILLS.none { it.displayName.contains("(") })

        // Tuyệt đối không xác định theo tên vũ khí
        assertEquals(null, AutoConfig.findMainSkill("Đao"))
        assertEquals(null, AutoConfig.findMainSkill("Kiếm"))
        assertEquals(null, AutoConfig.findMainSkill("Quyền"))
        assertEquals(null, AutoConfig.findMainSkill("Thương"))
        assertEquals("dat ma do giang", AutoConfig.findMainSkill("Đạt Ma Độ Giang (Quyền)")?.id)

        val thieuLam = AutoConfig.skills9xForSect("Thiếu Lâm")
        assertEquals(3, thieuLam.size)
        assertEquals(AutoConfig.ORBIT_MELEE, AutoConfig.findMainSkill("Đạt Ma Độ Giang")?.combatStyle)
        assertEquals(AutoConfig.ORBIT_MELEE, AutoConfig.findMainSkill("Hoành Tảo Thiên Quân")?.combatStyle)
        assertEquals(AutoConfig.ORBIT_RANGED, AutoConfig.findMainSkill("Vô Tướng Trảm")?.combatStyle)

        val thienVuong = AutoConfig.skills9xForSect("Thiên Vương")
        assertEquals(3, thienVuong.size)
        assertTrue(thienVuong.all { it.combatStyle == AutoConfig.ORBIT_MELEE })

        val thuyYen = AutoConfig.skills9xForSect("Thúy Yên")
        assertEquals(2, thuyYen.size)
        assertTrue(thuyYen.all { it.combatStyle == AutoConfig.ORBIT_RANGED })

        val caiBang = AutoConfig.skills9xForSect("Cái Bang")
        assertEquals(2, caiBang.size)
        assertTrue(caiBang.all { it.combatStyle == AutoConfig.ORBIT_RANGED })

        val voDang = AutoConfig.skills9xForSect("Võ Đang")
        assertEquals(2, voDang.size)
        assertEquals(AutoConfig.ORBIT_RANGED, AutoConfig.findMainSkill("Thiên Địa Vô Cực")?.combatStyle)
        assertEquals(AutoConfig.ORBIT_MELEE, AutoConfig.findMainSkill("Nhân Kiếm Hợp Nhất")?.combatStyle)

        assertTrue(AutoConfig.skills9xForSect("Chưa rõ").isEmpty())

        // Khi chưa chọn chiêu 9x ở chế độ Theo chiêu, app không tự chọn cách di chuyển
        assertEquals(null, AutoConfig(thapNeDon = true, thapMainSkill = "").resolvedOrbitCombatStyle())
        assertEquals(
            AutoConfig.ORBIT_RANGED,
            AutoConfig(thapNeDon = true, thapMainSkill = "vo tuong tram").resolvedOrbitCombatStyle()
        )
        assertEquals(
            AutoConfig.ORBIT_MELEE,
            AutoConfig(thapNeDon = true, thapMainSkill = "dat ma do giang").resolvedOrbitCombatStyle()
        )
        assertEquals(
            AutoConfig.ORBIT_MELEE,
            AutoConfig(thapNeDon = true, thapMainSkill = "nhan kiem hop nhat").resolvedOrbitCombatStyle()
        )
    }

    @Test
    fun scannerScript_tracksQueHoaTuuAndTheGiaoDichCounters() {
        val scan = GameScriptInjector.buildPeriodicWatchdogAndScanScript(0)
        assertTrue(scan.contains("getStat('theGd')"))
        assertTrue(scan.contains("Thẻ GD"))
        assertTrue(scan.contains("getStat('qht')"))
        assertTrue(scan.contains("Quế Hoa Tửu("))
        assertTrue(scan.contains("__vlm-stealth"))
    }

    @Test
    fun autoScript_usesStealthHiddenModalForBackgroundActions() {
        val cfgJson = """{"on":true,"dt":true,"pb":true,"qua":true,"pd":true,"knbMua":1000,"doiNguyenLieu":["Đại Hồng Bao"]}"""
        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, cfgJson, 0L, immediate = true)
        assertTrue(script.contains("__vlm-stealth"))
        assertTrue(script.contains("__vlmStealth"))
        assertTrue(script.contains("closeModalCleanly"))
        assertTrue(script.contains("opacity: 0.001 !important"))
        assertTrue(script.contains("left: -99999px !important"))
        assertTrue(script.contains("pointer-events: none !important"))
    }

    @Test
    fun sellExcessScript_coversHiddenBagFlow() {
        val excessScript = GameScriptInjector.buildSellExcessItemsScript(2, "tok_ex_2")
        assertTrue(excessScript.contains("const tabIdx = 2;"))
        assertTrue(excessScript.contains("ban thua"))
        assertTrue(excessScript.contains("openBagModalHidden"))
        assertTrue(excessScript.contains("openBagContainerHidden"))
        assertTrue(excessScript.contains("findVisibleBagTabPane"))
        assertTrue(excessScript.contains("parseFloat(st.opacity) === 0"))
        assertTrue(excessScript.contains("findBagButtonWithOverflow"))
        assertTrue(excessScript.contains("u20more"))
        assertTrue(excessScript.contains("findSellConfirmBtn(excessBtn, preBtns)"))
        assertTrue(excessScript.contains("onExcessSellResult"))
        assertTrue(excessScript.contains("xac dinh"))
        assertTrue(excessScript.contains("window.confirm = function() { return true; }"))
        assertTrue(excessScript.contains("__vlm-stealth"))
        assertTrue(excessScript.contains("#cfModal"))
        assertTrue(excessScript.contains("#confirmModal"))
        assertTrue(excessScript.contains(".modal-backdrop"))
        assertTrue(excessScript.contains("#u20pop"))
        assertTrue(excessScript.contains("#t-inv"))
        assertTrue(excessScript.contains("#t-bag"))
        assertTrue(excessScript.contains("#p-inv"))
        assertTrue(excessScript.contains("left: -99999px !important"))
        assertTrue(excessScript.contains("opacity: 0.001 !important"))
    }

    @Test
    fun loginScriptAndDeviceProfiler_enforceSlowNetworkSafePacing() {
        val loginScript = GameScriptInjector.buildAutoLoginStepScript(
            tabIndex = 0,
            username = "testuser",
            password = "secret"
        )
        assertTrue(loginScript.contains("isBtnBusyOrDisabled"))
        assertTrue(loginScript.contains("timeSinceLastSubmit < 4500"))
        assertTrue(loginScript.contains("__lastCharGoTime || 0) < 4500"))
        assertTrue(loginScript.contains("__lastStartBtnTime || 0) < 3000"))
        assertTrue(loginScript.contains("__lastDialogActionTime || 0) < 2500"))
        assertTrue(DeviceProfiler.tabStaggerMs() >= 1350L)
        assertTrue(DeviceProfiler.loginStepStaggerMs() >= 650L)
        assertTrue(DeviceProfiler.loginRoundIntervalMs() >= 2200L)
    }

    @Test
    fun renderOptimizationAndThermalScripts_configureMapHidingAndBackgroundSkip() {
        val enabledScript = GameScriptInjector.buildRenderOptimizationScript(
            hideMap = true
        )
        assertTrue(enabledScript.contains("__vlmHideMap = !!hideMap"))
        assertFalse(enabledScript.contains("__vlmHideMonsters"))
        assertTrue(enabledScript.contains("__vlm-hide-map"))
        assertFalse(enabledScript.contains("__vlm-hide-monsters"))
        assertTrue(enabledScript.contains("ensureClearedForFrame"))
        assertTrue(enabledScript.contains("shouldSkipAllRender"))
        assertTrue(enabledScript.contains("WebGLRenderingContext"))
        assertTrue(enabledScript.endsWith("(true);"))

        val disabledScript = GameScriptInjector.buildRenderOptimizationScript(
            hideMap = false
        )
        assertTrue(disabledScript.endsWith("(false);"))

        val fpsScript = GameScriptInjector.buildFpsLimiterScript(30, isEmulator = false)
        assertTrue(fpsScript.contains("Math.min(elapsed, 155)"))
        assertTrue(fpsScript.contains("__vlmUltraLightSyncRenderFlag"))
        assertTrue(fpsScript.contains("__vlmMultiTabUnselected"))
        assertTrue(enabledScript.contains("__vlmUltraLightSkipRender"))
        assertTrue(enabledScript.contains("__vlmMultiTabUnselected"))
        assertTrue(fpsScript.contains("__vlmFrameSeq"))

        val gcScript = GameScriptInjector.buildDomGarbageCollectionScript()
        assertTrue(gcScript.contains("items.length > 12"))
        assertTrue(gcScript.contains("const maxFloating = 4;"))
    }

    @Test
    fun afterDailyTransition_protectsPostActivityTowerAndFarmReturn() {
        val afterTowerJson = """{"on":true,"dt":true,"st":true,"pb":true,"tbk":true,"afterDailyEnabled":true,"afterDailyFarm":false,"thap":true,"thapAfterMode":"ORBIT"}"""
        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, afterTowerJson, 0L, immediate = true)
        assertTrue(script.contains("if (A.cool.st_soft_skip && nowSweep7 >= A.cool.st_soft_skip) delete A.cool.st_soft_skip;"))
        assertTrue(script.contains("if (A.cool.pb_soft_skip && nowSweep7 >= A.cool.pb_soft_skip) delete A.cool.pb_soft_skip;"))
        assertTrue(script.contains("if (A.cool.pld_skip && nowSweep7 >= A.cool.pld_skip) delete A.cool.pld_skip;"))
        assertTrue(script.contains("A.dtLastProgressAt > 0 && (Date.now() - A.dtLastProgressAt > 30 * 60000)"))
        assertTrue(script.contains("A.stNoHelperSince"))
        assertTrue(script.contains("now - A.pldIdleSince > devTiming.pldIdleMs"))
        assertTrue(script.contains("now + 30 * 60000"))
        assertTrue(script.contains("A.pbxDomVerifiedToday"))
        assertTrue(script.contains("getPbApiRem"))
        assertTrue(script.contains("if (inTowerRightNow)"))
        assertTrue(script.contains("tower_reenter"))
        assertTrue(script.contains("apiSaysNotTower"))
        assertTrue(script.contains("stSaysNotTower"))
        assertTrue(script.contains("pldDoneA"))
        assertTrue(script.contains("(mode === 'quest' || mode === 'dg' || mode === 'tbk')"))
        assertTrue(script.contains("acts.push('PhongLangDo')"))
    }

    @Test
    fun dungeonDetection_ignoresWeeklyBossUsesDataDgAndDeviceProfileTimings() {
        val cfgJson = """{"on":true,"dt":true,"st":true,"pb":true,"tbk":true,"afterDailyEnabled":true,"afterDailyFarm":false,"thap":true}"""
        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, cfgJson, 0L, immediate = true)
        assertTrue(script.contains("function analyzeDungeonPanelDom(root, isShownFn)"))
        assertTrue(script.contains("root.querySelectorAll('button[data-dg], [data-dg]')"))
        assertTrue(script.contains("b.id === 'wbGo' || b.id === 'wbClaim'"))
        assertTrue(script.contains("bt === 'khieu chien' || bt === 'nhan ruong tuan'"))
        assertTrue(script.contains("function detectDungeonExhaustedInLiveUi()"))
        assertTrue(script.contains("het luot pho ban"))
        assertTrue(script.contains("function getDeviceProfileTiming()"))
        assertTrue(script.contains("pbModalPollMs: 2800"))
        assertTrue(script.contains("pbFirstProbeMs: 15000"))
        assertTrue(script.contains("pbSecondProbeMs: 34000"))
        assertTrue(script.contains("pbFirstProbeMs: 12000"))
        assertTrue(script.contains("hetCount + zeroCount >= 2"))
    }

    @Test
    fun daTauLdtAndCloudPhoneModalResilience_includeDomFallbackAndScaledWaits() {
        val cfgJson = """{"on":true,"dt":true,"ldtMua":true,"k2k":20,"pb":true,"st":true,"theGiaoDich":true,"knbMua":100}"""
        val prevMode = com.example.webview.DeviceProfiler.currentMode()
        try {
            com.example.webview.DeviceProfiler.setSelectedMode(com.example.webview.DeviceOptimizationMode.CLOUD_PHONE)
            val pilot = GameAutoPilot(
                scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
                tabCount = { 1 },
                initialConfigJsonForTab = { null },
                webViewAt = { null },
                isTabActive = { false },
                isSystemRunning = { true }
            )
            val script = pilot.buildAutoScript(0, cfgJson, 0L, immediate = true)
            assertTrue(script.contains("window.__deviceOptProfile = 'cloud_phone'"))
            assertTrue(script.contains("function getCloudSafeDomTiming()"))
            assertTrue(script.contains("modalOpenWaitMs: 3800"))
            assertTrue(script.contains("apiActionMs: 6000"))
            assertTrue(script.contains("async function ensureHiddenModalReady(maxWaitMs)"))
            assertTrue(script.contains("if (A.cfg.thapNeDon || !I || I._fallback) return;"))
            assertTrue(script.contains("else if (dayGet('ldtMuaDone') > 0) {\n        dayClear('ldtMuaDone');"))
            assertTrue(script.contains("async function buyLdtFromHiddenKtcDom(maxQty)"))
            assertTrue(script.contains("root.querySelector('[data-ktc=\"ldt\"]')"))
            assertTrue(script.contains("var buyN = Math.min(needNow, afford);"))
            assertTrue(script.contains("var roundBought = Math.max(apiAdded, infoAdded);"))
            assertTrue(script.contains("if (!I._fallback && (I.ldtMax | 0) > 0)"))
        } finally {
            com.example.webview.DeviceProfiler.setSelectedMode(prevMode)
        }
    }

    @Test
    fun tower1000DailyLimitAndSatThuQuotas_injectPostTowerAndBuffRestoreLogic() {
        val rawJson = """{"on":true,"thapNeDon":true,"st":true,"stUseMax":12,"onlyTowerHetAction":"SAT_THU","onlyTowerStMax":8,"afterDailyEnabled":true,"thap":true,"afterTowerHetAction":"SAT_THU","afterTowerStMax":5,"farmMap":"Vi sơn đảo"}"""
        val cfg = com.example.webview.AutoConfig(
            on = true,
            thapNeDon = true,
            st = true,
            stUseMax = 12,
            onlyTowerHetAction = com.example.webview.AutoConfig.THAP_HET_SAT_THU,
            onlyTowerStMax = 8,
            afterDailyEnabled = true,
            thap = true,
            afterTowerHetAction = com.example.webview.AutoConfig.THAP_HET_SAT_THU,
            afterTowerStMax = 5,
            farmMap = "Vi sơn đảo"
        )
        assertEquals(12, cfg.stUseMax)
        assertEquals(com.example.webview.AutoConfig.THAP_HET_SAT_THU, cfg.onlyTowerHetAction)
        assertEquals(8, cfg.onlyTowerStMax)
        assertEquals(com.example.webview.AutoConfig.THAP_HET_SAT_THU, cfg.afterTowerHetAction)
        assertEquals(5, cfg.afterTowerStMax)

        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, rawJson, 0L, immediate = true)
        assertTrue(script.contains("function isTowerApiExhausted(I)"))
        assertTrue(script.contains("function isTowerDailyDoneForRun(I)"))
        assertTrue(script.contains("function getPostTowerStQuotaInfo(I)"))
        assertTrue(script.contains("function isPostTowerStActiveNow(I)"))
        assertTrue(script.contains("function detectTower1000InLiveUi()"))
        assertTrue(script.contains("async function probeTowerInQuestTab()"))
        assertTrue(script.contains("dayAdd('thap1000Done', 1)"))
        assertTrue(script.contains("dayAdd('stThapUsed', lbDelta)"))
        assertTrue(script.contains("dayAdd('stDailyUsed', lbDelta)"))
        assertTrue(script.contains("if (A.cfg.thapNeDon && !isTowerDailyDoneForRun(I)) return;"))
        assertTrue(script.contains("var modalTasks = (A.cfg.thapNeDon && !isTowerDailyDoneForRun(Ipre)) ? ["))
        assertTrue(script.contains("var allowPostTowerFarmA = towerDoneA && postStDoneA"))
        assertTrue(script.contains("if (isTowerDailyDoneForRun(A.info)) return false;"))
    }

    @Test
    fun doiNguyenLieuThua_prioritizesDaiHongBaoBeforeOtherItems() {
        assertTrue(com.example.webview.AutoConfig.isDaiHongBaoItem("Đại Hồng Bao"))
        assertFalse(com.example.webview.AutoConfig.isDaiHongBaoItem("Hồng Bao"))

        val ordered = com.example.webview.AutoConfig.orderedDoiNguyenLieu(
            listOf("Quế Hoa Tửu", "Hồng Bao", "Đại Hồng Bao", "Tiên Thảo Lộ")
        )
        assertEquals("Đại Hồng Bao", ordered.first())

        val inputJson = """{"on":true,"doiNguyenLieu":["Hồng Bao","Quế Hoa Tửu","Đại Hồng Bao"]}"""
        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, inputJson, 0L, immediate = true)
        assertTrue(script.contains("var isDaiHongBao = function (name)"))
        assertTrue(script.contains("var blockedByDaiHongBao = false;"))
        assertTrue(script.contains("if (isDaiHongBao(ten) && dAfter !== null && dAfter.n < dAfter.mx)"))
        assertTrue(script.contains("else if (blockedByDaiHongBao)"))
        assertTrue(script.contains("A.cool.evHongBao = Date.now() + 3 * 60000;"))
    }

    @Test
    fun newH5LoginAndRealtimeBridge_handlesSvChonH5LostAndRealtimeState() {
        val loginScript = GameScriptInjector.buildAutoLoginStepScript(0, "user01", "pass01")
        assertTrue(loginScript.contains("tryConfirmServerSelect"))
        assertTrue(loginScript.contains("svChon"))
        assertTrue(loginScript.contains("svOk"))
        assertTrue(loginScript.contains("h5bt"))
        assertTrue(loginScript.contains("h5lost"))
        assertTrue(loginScript.contains("h5lGo"))
        assertTrue(loginScript.contains("utBack"))

        val bridgeScript = GameScriptInjector.buildRealtimeStateBridgeScript(0)
        assertTrue(bridgeScript.contains("__vlRealtimeBridgeInstalled"))
        assertTrue(bridgeScript.contains("d.vlm !== 'st'"))
        assertTrue(bridgeScript.contains("onGameStateScanned"))

        val watchdogScript = GameScriptInjector.buildPeriodicWatchdogAndScanScript(0)
        assertTrue(watchdogScript.contains("svChon"))
        assertTrue(watchdogScript.contains("heroName"))
        assertTrue(watchdogScript.contains("evDhb"))
        assertTrue(watchdogScript.contains("bossHkKills"))

        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val autoScript = pilot.buildAutoScript(0, """{"on":true}""", 0L, immediate = true)
        assertTrue(autoScript.contains("'svChon', 'svOk', 'h5lost', 'h5bt'"))
    }

    @Test
    fun weeklyBossAndH5ServerTruthAndSkiaOptimizations_areSyncedToMainAndroid() {
        val cfg = AutoConfig(on = true, wb = true)
        assertTrue(cfg.wb)
        assertFalse(AutoConfig().wb)

        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, """{"on":true,"wb":true}""", 0L, immediate = true)
        assertTrue(script.contains("function readServerTruth(I)"))
        assertTrue(script.contains("function syncServerTruthAux(I)"))
        assertTrue(script.contains("function readExactTowerSnapshot()"))
        assertTrue(script.contains("function applyStandardGamePrefsOnce(I)"))
        assertTrue(script.contains("async function bossTuanAction(I)"))
        assertTrue(script.contains("wb.claim"))
        assertTrue(script.contains("wbSummary"))
        assertTrue(script.contains("wbRank === 'S'"))
        assertTrue(script.contains("treoMayToiManHinh: false"))
        assertTrue(script.contains("smartTgd: false"))

        val renderOpt = GameScriptInjector.buildRenderOptimizationScript(true)
        assertTrue(renderOpt.contains("createLinearGradient"))
        assertTrue(renderOpt.contains("NOOP_GRAD"))
        val gcScript = GameScriptInjector.buildDomGarbageCollectionScript()
        assertTrue(gcScript.contains("#logs"))
        val rtBridge = GameScriptInjector.buildRealtimeStateBridgeScript(0)
        assertTrue(rtBridge.contains("h5.twNg"))
    }

    @Test
    fun lienDauFeature_autoConfigDefaultsAndScriptRpcAndKnbReservePresent() {
        val def = AutoConfig()
        assertFalse(def.lienDau)
        assertEquals(0, def.lienDauMua)
        assertEquals(20, AutoConfig.LIEN_DAU_MUA_MAX)

        val enabled = AutoConfig(on = true, lienDau = true, lienDauMua = 6)
        assertTrue(enabled.lienDau)
        assertEquals(6, enabled.lienDauMua)

        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, """{"on":true,"lienDau":true,"lienDauMua":6}""", 0L, immediate = true)
        assertTrue(script.contains("function getLienDauKnbkReserve(I)"))
        assertTrue(script.contains("async function lienDau(I)"))
        assertTrue(script.contains("h5Rpc('dt.xem'"))
        assertTrue(script.contains("h5Rpc('dt.mua'"))
        assertTrue(script.contains("h5Rpc('dt.danh'"))
        assertTrue(script.contains("lienDauSummary"))
        assertTrue(script.contains("\"lienDau\":true"))
        assertTrue(script.contains("\"lienDauMua\":6"))
    }

    @Test
    fun towerTransition_blocksInterruptionDuringActiveBossStOrRunAndHardensIsInTowerNow() {
        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, """{"on":true,"thapNeDon":true,"st":true,"stUseMax":5}""", 0L, immediate = true)
        assertTrue(script.contains("function getLiveCombatBlocker(I)"))
        assertTrue(script.contains("var satInProgressNow"))
        assertTrue(script.contains("var blockerSettling"))
        assertTrue(script.contains("var allowJustSavedTower = justSaved && !liveBlocker && !blockerSettling;"))
        assertTrue(script.contains("h5TwSt.run.mode !== 'tw'"))
        assertTrue(script.contains("if (I.dead || liveBlocker || blockerSettling)"))
    }

    @Test
    fun phoBanMu_andTenMinAutoSell_configRoundTripAndScriptParity() {
        val def = AutoConfig()
        assertFalse(def.pbMu)
        assertEquals(0, def.pbMuFloor)
        assertEquals("", def.pbMuClass)
        assertTrue(def.pbMuAutoSell)
        assertEquals(1, def.pbMuSellTier)
        assertTrue(def.autoSellJunk)

        val pilot = GameAutoPilot(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            tabCount = { 1 },
            initialConfigJsonForTab = { null },
            webViewAt = { null },
            isTabActive = { false },
            isSystemRunning = { true }
        )
        val script = pilot.buildAutoScript(0, """{"on":true,"pb":false,"pbMu":true,"pbMuFloor":5,"pbMuClass":"ELF","pbMuAutoSell":true,"pbMuSellTier":3,"autoSellJunk":false}""", 0L, immediate = true)
        assertTrue(script.contains("MU_TIER_MAP"))
        assertTrue(script.contains("syncMuStateAndAutoSell"))
        assertTrue(script.contains("runNextMuDungeonNow"))
        assertTrue(script.contains("ngt.xem"))
        assertTrue(script.contains("ngt.lop"))
        assertTrue(script.contains("ngt.hien"))
        assertTrue(script.contains("ngt.ban"))
        assertTrue(script.contains("pbMuSummary"))
        assertTrue(script.contains("h5Get('sellUnmatched')"))
        assertTrue(script.contains("\"pbMu\":true"))
        assertTrue(script.contains("\"pbMuFloor\":5"))
        assertTrue(script.contains("\"pbMuClass\":\"ELF\""))
        assertTrue(script.contains("\"autoSellJunk\":false"))
    }
}
