package dev.ridill.bareminimum.core.common.flow

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/*
 * `combine` from kotlinx.coroutines has typed overloads for up to five flows only. Past that it
 * hands the transform an `Array<*>`, which callers must cast element by element. These overloads
 * do that cast once, here, so a caller gets a typed tuple. Each cast is safe because the array is
 * filled from the flows in the order they are passed.
 */

/** The latest values of 4 flows, emitted by [combineTuple]. */
public data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/** The latest values of 5 flows, emitted by [combineTuple]. */
public data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

/** The latest values of 6 flows, emitted by [combineTuple]. */
public data class Tuple6<A, B, C, D, E, F>(val a: A, val b: B, val c: C, val d: D, val e: E, val f: F)

/** The latest values of 7 flows, emitted by [combineTuple]. */
public data class Tuple7<A, B, C, D, E, F, G>(val a: A, val b: B, val c: C, val d: D, val e: E, val f: F, val g: G)

/** The latest values of 8 flows, emitted by [combineTuple]. */
public data class Tuple8<A, B, C, D, E, F, G, H>(val a: A, val b: B, val c: C, val d: D, val e: E, val f: F, val g: G, val h: H)

/** The latest values of 9 flows, emitted by [combineTuple]. */
public data class Tuple9<A, B, C, D, E, F, G, H, I>(val a: A, val b: B, val c: C, val d: D, val e: E, val f: F, val g: G, val h: H, val i: I)

/** Combines 6 flows into a [Tuple6] that emits whenever any of them emits, as `combine` does. */
@Suppress("UNCHECKED_CAST")
public fun <A, B, C, D, E, F> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
    flowD: Flow<D>,
    flowE: Flow<E>,
    flowF: Flow<F>,
): Flow<Tuple6<A, B, C, D, E, F>> = combine<Any?, Tuple6<A, B, C, D, E, F>>(flowA, flowB, flowC, flowD, flowE, flowF) { v ->
    Tuple6(v[0] as A, v[1] as B, v[2] as C, v[3] as D, v[4] as E, v[5] as F)
}

/** Combines 7 flows into a [Tuple7] that emits whenever any of them emits, as `combine` does. */
@Suppress("UNCHECKED_CAST")
public fun <A, B, C, D, E, F, G> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
    flowD: Flow<D>,
    flowE: Flow<E>,
    flowF: Flow<F>,
    flowG: Flow<G>,
): Flow<Tuple7<A, B, C, D, E, F, G>> = combine<Any?, Tuple7<A, B, C, D, E, F, G>>(flowA, flowB, flowC, flowD, flowE, flowF, flowG) { v ->
    Tuple7(v[0] as A, v[1] as B, v[2] as C, v[3] as D, v[4] as E, v[5] as F, v[6] as G)
}

/** Combines 8 flows into a [Tuple8] that emits whenever any of them emits, as `combine` does. */
@Suppress("UNCHECKED_CAST")
public fun <A, B, C, D, E, F, G, H> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
    flowD: Flow<D>,
    flowE: Flow<E>,
    flowF: Flow<F>,
    flowG: Flow<G>,
    flowH: Flow<H>,
): Flow<Tuple8<A, B, C, D, E, F, G, H>> = combine<Any?, Tuple8<A, B, C, D, E, F, G, H>>(flowA, flowB, flowC, flowD, flowE, flowF, flowG, flowH) { v ->
    Tuple8(v[0] as A, v[1] as B, v[2] as C, v[3] as D, v[4] as E, v[5] as F, v[6] as G, v[7] as H)
}

/** Combines 9 flows into a [Tuple9] that emits whenever any of them emits, as `combine` does. */
@Suppress("UNCHECKED_CAST")
public fun <A, B, C, D, E, F, G, H, I> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
    flowD: Flow<D>,
    flowE: Flow<E>,
    flowF: Flow<F>,
    flowG: Flow<G>,
    flowH: Flow<H>,
    flowI: Flow<I>,
): Flow<Tuple9<A, B, C, D, E, F, G, H, I>> = combine<Any?, Tuple9<A, B, C, D, E, F, G, H, I>>(flowA, flowB, flowC, flowD, flowE, flowF, flowG, flowH, flowI) { v ->
    Tuple9(v[0] as A, v[1] as B, v[2] as C, v[3] as D, v[4] as E, v[5] as F, v[6] as G, v[7] as H, v[8] as I)
}

/** Combines 2 flows into a [Pair] that emits whenever either of them emits, as `combine` does. */
public fun <A, B> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
): Flow<Pair<A, B>> = combine(flowA, flowB, ::Pair)

/** Combines 3 flows into a [Triple] that emits whenever any of them emits, as `combine` does. */
public fun <A, B, C> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
): Flow<Triple<A, B, C>> = combine(flowA, flowB, flowC, ::Triple)

/** Combines 4 flows into a [Tuple4] that emits whenever any of them emits, as `combine` does. */
public fun <A, B, C, D> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
    flowD: Flow<D>,
): Flow<Tuple4<A, B, C, D>> = combine(flowA, flowB, flowC, flowD, ::Tuple4)

/** Combines 5 flows into a [Tuple5] that emits whenever any of them emits, as `combine` does. */
public fun <A, B, C, D, E> combineTuple(
    flowA: Flow<A>,
    flowB: Flow<B>,
    flowC: Flow<C>,
    flowD: Flow<D>,
    flowE: Flow<E>,
): Flow<Tuple5<A, B, C, D, E>> = combine(flowA, flowB, flowC, flowD, flowE, ::Tuple5)
