package com.zurrtum.create.gametest;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * With {@code -Dcreate-onward.auditMixins}, applies every mixin of this side, lists the ones that no longer fit and exits before the game starts.
 */
public class MixinAudit implements PreLaunchEntrypoint, IMixinErrorHandler {
	private static final Set<String> FAILURES = new TreeSet<>();

	@Override
	public void onPreLaunch() {
		if (System.getProperty("create-onward.auditMixins") == null) {
			return;
		}
		Mixins.registerErrorHandlerClass(MixinAudit.class.getName());
		Set<String> targets = targets();
		for (String target : targets) {
			try {
				Class.forName(target, false, getClass().getClassLoader());
			} catch (Throwable error) {
				Throwable cause = error;
				while (cause.getCause() != null) {
					cause = cause.getCause();
				}
				FAILURES.add(target + ": " + cause);
			}
		}
		FAILURES.forEach(failure -> System.out.println("FAILED " + failure));
		System.out.println(FAILURES.size() + " failures in " + targets.size() + " mixin targets");
		System.exit(FAILURES.isEmpty() && !targets.isEmpty() ? 0 : 1);
	}

	/**
	 * Mixin's own audit stops at the first failure and doesn't share its list of targets.
	 */
	private static Set<String> targets() {
		try {
			Object processor = field(MixinEnvironment.getCurrentEnvironment().getActiveTransformer(), "processor");
			Set<String> targets = new TreeSet<>();
			for (Object config : (List<?>) field(processor, "configs")) {
				((IMixinConfig) config).getTargets().forEach(target -> targets.add(target.replace('/', '.')));
			}
			return targets;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object field(Object owner, String name) throws ReflectiveOperationException {
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(owner);
	}

	@Override
	public ErrorAction onPrepareError(IMixinConfig config, Throwable error, IMixinInfo mixin, ErrorAction action) {
		return record(mixin, error);
	}

	@Override
	public ErrorAction onApplyError(String targetClassName, Throwable error, IMixinInfo mixin, ErrorAction action) {
		return record(mixin, error);
	}

	private static ErrorAction record(IMixinInfo mixin, Throwable error) {
		FAILURES.add(mixin.getClassName() + ": " + error.getMessage());
		return ErrorAction.WARN;
	}
}
