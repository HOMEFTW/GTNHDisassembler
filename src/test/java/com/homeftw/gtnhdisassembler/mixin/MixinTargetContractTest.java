package com.homeftw.gtnhdisassembler.mixin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.io.IOException;
import java.io.InputStream;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import bartworks.util.BWUtil;
import gregtech.api.util.GTModHandler;

public class MixinTargetContractTest {

	@Test
	public void targetMethodsRetainExpectedConstructorCountsAndRemovableArgumentOrdinals() throws IOException {
		assertMethodContract(GTModHandler.class, MixinTargets.GT_ADD_CRAFTING_RECIPE,
				"gregtech/api/util/GTShapedRecipe", MixinTargets.GT_SHAPED_INIT, 2, 3);
		assertMethodContract(GTModHandler.class, MixinTargets.GT_ADD_SHAPELESS_RECIPE,
				"gregtech/api/util/GTShapelessRecipe", MixinTargets.GT_SHAPELESS_INIT, 2, 2);
		assertMethodContract(BWUtil.class, MixinTargets.BW_CREATE_CRAFTING_RECIPE, "gregtech/api/util/GTShapedRecipe",
				MixinTargets.GT_SHAPED_INIT, 1, 3);
	}

	private static void assertMethodContract(Class<?> targetClass, String methodTarget, String constructorOwner,
			String constructorDescriptor, int expectedConstructorCount, int removableBooleanOrdinal)
			throws IOException {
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

		int matchingNewCount = 0;
		int matchingConstructorCount = 0;
		for (AbstractInsnNode instruction = targetMethod.instructions
				.getFirst(); instruction != null; instruction = instruction.getNext()) {
			if (instruction.getOpcode() == Opcodes.NEW && instruction instanceof TypeInsnNode
					&& ((TypeInsnNode) instruction).desc.equals(constructorOwner)) {
				matchingNewCount++;
			}
			if (instruction.getOpcode() == Opcodes.INVOKESPECIAL && instruction instanceof MethodInsnNode) {
				MethodInsnNode call = (MethodInsnNode) instruction;
				if (call.owner.equals(constructorOwner) && call.name.equals("<init>")
						&& call.desc.equals(constructorDescriptor)) {
					matchingConstructorCount++;
				}
			}
		}
		assertEquals("Expected exactly " + expectedConstructorCount + " NEW instructions for " + constructorOwner
				+ " in " + targetClass.getName() + "." + methodTarget, expectedConstructorCount, matchingNewCount);
		assertEquals(
				"Expected exactly " + expectedConstructorCount + " matching " + constructorOwner + ".<init>"
						+ constructorDescriptor + " calls in " + targetClass.getName() + "." + methodTarget,
				expectedConstructorCount, matchingConstructorCount);

		assertNotNull("Missing local variable table for " + targetClass.getName() + "." + methodTarget,
				targetMethod.localVariables);
		assertFalse("Empty local variable table for " + targetClass.getName() + "." + methodTarget,
				targetMethod.localVariables.isEmpty());
		int argumentSlot = (targetMethod.access & Opcodes.ACC_STATIC) == 0 ? 1 : 0;
		int booleanOrdinal = 0;
		Integer removableSlot = null;
		for (Type argumentType : Type.getArgumentTypes(targetMethod.desc)) {
			if (argumentType.getSort() == Type.BOOLEAN) {
				if (booleanOrdinal == removableBooleanOrdinal) {
					removableSlot = argumentSlot;
				}
				booleanOrdinal++;
			}
			argumentSlot += argumentType.getSize();
		}
		assertNotNull("Missing boolean argument ordinal " + removableBooleanOrdinal + " in " + targetClass.getName()
				+ "." + methodTarget, removableSlot);

		LocalVariableNode removableLocal = null;
		for (LocalVariableNode local : targetMethod.localVariables) {
			if (local.name.equals("aRemovable")) {
				removableLocal = local;
				break;
			}
		}
		assertNotNull("Missing aRemovable local variable contract in " + targetClass.getName() + "." + methodTarget,
				removableLocal);
		assertEquals("aRemovable must remain boolean in " + targetClass.getName() + "." + methodTarget,
				Type.BOOLEAN_TYPE.getDescriptor(), removableLocal.desc);
		assertEquals("aRemovable moved from boolean argsOnly ordinal " + removableBooleanOrdinal + " in "
				+ targetClass.getName() + "." + methodTarget, removableSlot.intValue(), removableLocal.index);
	}
}
