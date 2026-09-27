package net.casual.championships.tests

import net.casual.arcade.gametest.TestSuite
import net.casual.arcade.gametest.TestSuiteProvider
import net.casual.arcade.gametest.utils.TestUtils

object CasualServerTests: TestSuiteProvider {
    override fun getTestSuites(): Set<TestSuite> {
        return TestUtils.findTestSuiteObjects("net.casual.championships")
    }

    override fun suppressSystemChat(): Boolean {
        return true
    }
}
