package geneticalgorithm;

import main.Settings;
import owl.ltl.Conjunction;
import owl.ltl.Formula;
import owl.ltl.tlsf.Tlsf;
import utils.FormulaUtils;
import utils.TlsfUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * The six formula sections of a basic TLSF specification, grouped by side.
 *
 * <p>Assumption side: {@link #INITIALLY} (initial state), {@link #REQUIRE}
 * (invariant, under an implicit {@code G}) and {@link #ASSUME}. Guarantee side:
 * {@link #PRESET} (initial state), {@link #ASSERT} (invariant, under an
 * implicit {@code G}) and {@link #GUARANTEE}.</p>
 *
 * <p>Without {@code -all} ({@link Settings#MUTATE_ALL_SECTIONS}) the search
 * changes only {@link #ASSUME} and {@link #GUARANTEE}, as the published AuRUS
 * does.</p>
 */
enum SpecSection {
    INITIALLY, REQUIRE, ASSUME, PRESET, ASSERT, GUARANTEE;

    private static final SpecSection[] ASSUMPTION_SIDE = {INITIALLY, REQUIRE, ASSUME};
    private static final SpecSection[] GUARANTEE_SIDE = {PRESET, ASSERT, GUARANTEE};

    /** The conjuncts of this section in {@code spec}, in a canonical order. */
    List<Formula> conjuncts(Tlsf spec) {
        switch (this) {
            case INITIALLY:
                return FormulaUtils.splitConjunction(spec.initially());
            case REQUIRE:
                return FormulaUtils.splitConjunction(spec.require());
            case ASSUME:
                return FormulaUtils.splitConjunction(spec.assume());
            case PRESET:
                return FormulaUtils.splitConjunction(spec.preset());
            case ASSERT:
                return FormulaUtils.splitConjunctions(spec.assert_());
            default:
                return FormulaUtils.splitConjunctions(spec.guarantee());
        }
    }

    /** A copy of {@code spec} whose section is {@code conjuncts}; every other section is kept. */
    Tlsf replace(Tlsf spec, List<Formula> conjuncts) {
        switch (this) {
            case INITIALLY:
                return TlsfUtils.change_initially(spec, Conjunction.of(conjuncts));
            case REQUIRE:
                return TlsfUtils.change_require(spec, Conjunction.of(conjuncts));
            case ASSUME:
                return TlsfUtils.change_assume(spec, conjuncts);
            case PRESET:
                return TlsfUtils.change_preset(spec, Conjunction.of(conjuncts));
            case ASSERT:
                return TlsfUtils.change_assert(spec, conjuncts);
            default:
                return TlsfUtils.change_guarantees(spec, conjuncts);
        }
    }

    /** The number of conjuncts on one side of {@code spec}. */
    static int sideSize(Tlsf spec, boolean assumptionSide) {
        int size = 0;
        for (SpecSection section : assumptionSide ? ASSUMPTION_SIDE : GUARANTEE_SIDE) {
            size += section.conjuncts(spec).size();
        }
        return size;
    }

    /**
     * The section a mutation on one side changes. Without {@code -all} it is
     * {@link #ASSUME} or {@link #GUARANTEE} and no random number is drawn, so
     * the search is exactly the published one. With {@code -all} it is drawn
     * uniformly among the main section and the side's other non-empty
     * sections (initial state and invariant).
     */
    static SpecSection pick(Tlsf spec, boolean assumptionSide) {
        SpecSection main = assumptionSide ? ASSUME : GUARANTEE;
        if (!Settings.MUTATE_ALL_SECTIONS) {
            return main;
        }
        List<SpecSection> candidates = new ArrayList<>();
        for (SpecSection section : assumptionSide ? ASSUMPTION_SIDE : GUARANTEE_SIDE) {
            if (section == main || !section.conjuncts(spec).isEmpty()) {
                candidates.add(section);
            }
        }
        return candidates.get(Settings.RANDOM_GENERATOR.nextInt(candidates.size()));
    }
}
