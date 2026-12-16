package org.luckypray.dexkit.query.matchers

import com.google.flatbuffers.FlatBufferBuilder
import org.luckypray.dexkit.InnerInstructionMatcher
import org.luckypray.dexkit.InnerOperandType
import org.luckypray.dexkit.annotations.DexKitExperimentalApi
import org.luckypray.dexkit.query.matchers.base.StringMatcher

/**
 * One step of [MethodMatcher.instructions]. The first gap counts from the start of the method.
 * Later gaps count intervening instructions in either direction. An absent opcode list accepts
 * any opcode. Member types, owners and parameters are raw DEX descriptors.
 */
@DexKitExperimentalApi
class InstructionMatcher(
    val opcodes: List<Int>? = null,
    val operand: Operand = Operand.Any,
    val literal: Long? = null,
    val owner: StringMatcher? = null,
    val sameOwner: Boolean = false,
    val name: StringMatcher? = null,
    /** Return, field or class descriptor, or the contents of a string constant. */
    val type: StringMatcher? = null,
    val parameters: List<StringMatcher>? = null,
    val before: Boolean = false,
    val gap: IntRange = 0..Int.MAX_VALUE,
    /** Match any one of these predicates at this position. Child locations are ignored. */
    val alternatives: List<InstructionMatcher>? = null
) {
    enum class Operand(internal val code: Byte) {
        Any(InnerOperandType.None),
        Method(InnerOperandType.MethodRef),
        Field(InnerOperandType.FieldRef),
        Class(InnerOperandType.ClassRef),
        String(InnerOperandType.String),
        Literal(InnerOperandType.Literal)
    }

    init {
        require(gap.first >= 0 && !gap.isEmpty())
        require(opcodes == null || opcodes.all { it in 0..255 })
        require(alternatives == null || (opcodes == null && operand == Operand.Any))
        require(operand == Operand.Method || parameters == null)
        require(operand == Operand.Method || operand == Operand.Field ||
                (name == null && owner == null && !sameOwner))
        require(operand != Operand.Any && operand != Operand.Literal || type == null)
        require((operand == Operand.Literal) == (literal != null))
    }

    internal fun build(fbb: FlatBufferBuilder): Int = InnerInstructionMatcher.createInstructionMatcher(
        fbb,
        opcodes?.let { ops -> fbb.createByteVector(ByteArray(ops.size) { ops[it].toByte() }) } ?: 0,
        operand.code,
        literal ?: 0L,
        owner?.build(fbb) ?: 0,
        sameOwner,
        name?.build(fbb) ?: 0,
        type?.build(fbb) ?: 0,
        parameters?.let { params -> fbb.createVectorOfTables(params.map { it.build(fbb) }.toIntArray()) } ?: 0,
        before,
        gap.first.toUInt(),
        gap.last.toUInt(),
        alternatives?.let { choices -> fbb.createVectorOfTables(choices.map { it.build(fbb) }.toIntArray()) } ?: 0
    )
}
