package com.zurrtum.create.gametest;

import com.zurrtum.create.Create;
import com.zurrtum.create.gametest.mixin.GameTestHelperAccessor;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.minecraft.gametest.framework.GameTestHelper;

import java.lang.reflect.Method;

/**
 * Hands every test a {@link CreateGameTestHelper}.
 */
public abstract class CreateGameTests implements CustomTestMethodInvoker {
	@Override
	public void invokeTestMethod(GameTestHelper helper, Method method) throws ReflectiveOperationException {
		// Set by a dedicated and by an integrated server, and this is neither
		Create.SERVER = helper.getLevel().getServer();
		CreateGameTestHelper createHelper = CreateGameTestHelper.of(helper);
		if (FailureDump.ENABLED) {
			((GameTestHelperAccessor) helper).getTestInfo().addListener(new FailureDump());
		}
		method.invoke(this, createHelper);
	}
}
