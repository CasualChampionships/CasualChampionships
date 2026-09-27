package net.casual.championships.uhc.tests

import net.casual.arcade.gametest.TestSuite
import net.casual.championships.uhc.CasualUHC

abstract class UHCTestSuite: TestSuite() {
    final override val namespace: String = CasualUHC.MOD_ID
    final override val prefix: String = ""
}
