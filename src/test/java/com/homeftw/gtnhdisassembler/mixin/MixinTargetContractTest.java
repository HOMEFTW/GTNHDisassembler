package com.homeftw.gtnhdisassembler.mixin;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.InputStream;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import bartworks.util.BWUtil;
import gregtech.api.util.GTModHandler;

public class MixinTargetContractTest {

	@Test
	public void targetMethodsStillConstructExpectedRecipeTypes() throws IOException {
		assertMethodCallsConstructor(GTModHandler.class, MixinTargets.GT_ADD_CRAFTING_RECIPE,
				"gregtech/api/util/GTShapedRecipe", MixinTargets.GT_SHAPED_INIT);
		assertMethodCallsConstructor(GTModHandler.class, MixinTargets.GT_ADD_SHAPELESS_RECIPE,
				"gregtech/api/util/GTShapelessRecipe", MixinTargets.GT_SHAPELESS_INIT);
		assertMethodCallsConstructor(BWUtil.class, MixinTargets.BW_CREATE_CRAFTING_RECIPE,
				"gregtech/api/util/GTShapedRecipe", MixinTargets.GT_SHAPED_INIT);
	}

	private static void assertMethodCallsConstructor(Class<?> targetClass, String methodTarget, String constructorOwner,
			String constructorDescriptor) throws IOException {
		int descriptorStart = methodTarget.indexOf('(');
		String methodName = methodTarget.substring(0, descriptorStart);
		String methodDescriptor = methodTarget.substring(descriptorStart);
		String resource = "/" + targetClass.getName().replace('.', '/') + ".class";

		ClassNode classNode = new ClassNode();
		try (InputStream input = targetClass.getResourceAsStream(resource)) {
			assertNotNull("Missing class resource " + resource, input);
			new ClassReader(input).accept(classNode, 0);
		}

		MethodNode targetMethod = null;
		for (MethodNode method : classNode.methods) {
			if (method.name.equals(methodName) && method.desc.equals(methodDescriptor)) {
				targetMethod = method;
				break;
			}
		}
		assertNotNull("Missing target method " + targetClass.getName() + "." + methodTarget, targetMethod);

		for (AbstractInsnNode instruction = targetMethod.instructions
				.getFirst(); instruction != null; instruction = instruction.getNext()) {
			if (instruction.getOpcode() != Opcodes.INVOKESPECIAL || !(instruction instanceof MethodInsnNode)) {
				continue;
			}
			MethodInsnNode call = (MethodInsnNode) instruction;
			if (call.owner.equals(constructorOwner) && call.name.equals("<init>")
					&& call.desc.equals(constructorDescriptor)) {
				return;
			}
		}

		fail("Target method " + targetClass.getName() + "." + methodTarget + " does not call " + constructorOwner
				+ ".<init>" + constructorDescriptor);
	}
}
