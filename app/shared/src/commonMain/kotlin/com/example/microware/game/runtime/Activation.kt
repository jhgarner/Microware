package com.example.microware.game.runtime

import com.example.microware.util.Id

/** One time that a [logic] went off: the [sources] that triggered it, and the [effects] it had on objects. */
class Activation(val logic: Id, val sources: Set<ObjectState>, val effects: List<Effect>)

/** An action sending [mover] on its way, toward the [target] if it has one. */
class Effect(val mover: ObjectState, val target: ObjectState? = null)
