package com.github.jbgust.jsrm.infra.performance;

import com.github.jbgust.jsrm.calculation.Formula;
import com.github.jbgust.jsrm.infra.FormulaConfiguration;
import com.github.jbgust.jsrm.infra.JSRMConstant;
import com.github.jbgust.jsrm.infra.performance.function.NozzleExitPressureFunction;
import com.github.jbgust.jsrm.infra.performance.function.SafeMinValueFunction;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.objecthunter.exp4j.function.Function;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

import static com.github.jbgust.jsrm.infra.pressure.ChamberPressureCalculation.Results.*;
import static java.util.stream.Stream.of;

public enum PerformanceFormulas implements Formula {

    CHAMBER_PRESSURE_PA(new FormulaConfiguration("chamberPressureMPA * 1000000")
            .withVariables(chamberPressureMPA.name())
    ),

    NOZZLE_EXPANSION_RATIO(new FormulaConfiguration("aexit/throatArea")
            .withConstants(JSRMConstant.aexit)
            .withVariables(throatArea.name())
    ),

    NOZZLE_EXIT_PRESSURE(new FormulaConfiguration("NozzleExitPressure(CHAMBER_PRESSURE_PA, k2ph, MACH_SPEED_AT_NOZZLE_EXIT, patm)")
            .withDependencies("MACH_SPEED_AT_NOZZLE_EXIT", "CHAMBER_PRESSURE_PA")
            .withConstants(JSRMConstant.k2ph, JSRMConstant.patm)
            .withFunctions(Functions.nozzleExitPressure)
    ),

    SAFE_CHAMMBER_PRESSURE(new FormulaConfiguration("SafeMinValue(CHAMBER_PRESSURE_PA, patm*1000000, patm*1000000+1000)")
            .withDependencies("CHAMBER_PRESSURE_PA")
            .withConstants(JSRMConstant.patm)
            .withFunctions(Functions.safeMinValue)
    ),

    OPTIMUM_NOZZLE_EXPANSION_RATIO(new FormulaConfiguration("1/(((k2ph+1)/2)^(1/(k2ph-1))*(patm*1000000/SAFE_CHAMMBER_PRESSURE)^(1/k2ph) * " +
            "sqrt((k2ph+1)/(k2ph-1)*(1-(patm*1000000/SAFE_CHAMMBER_PRESSURE)^((k2ph-1)/k2ph))))")
            .withDependencies("SAFE_CHAMMBER_PRESSURE")
            .withConstants(JSRMConstant.patm, JSRMConstant.k2ph)
    ),

    DELIVERED_THRUST_COEFFICIENT(new FormulaConfiguration("etanoz * " +
            "sqrt(2*k2ph^2/(k2ph-1)*(2/(k2ph+1))^((k2ph+1)/(k2ph-1)) * " +
            "(1-(NOZZLE_EXIT_PRESSURE / SAFE_CHAMMBER_PRESSURE)^((k2ph-1)/k2ph)))+(NOZZLE_EXIT_PRESSURE - patm * 1000000) " +
            "/ SAFE_CHAMMBER_PRESSURE * NOZZLE_EXPANSION_RATIO")
            .withConstants(JSRMConstant.etanoz, JSRMConstant.patm, JSRMConstant.k2ph)
            .withDependencies("NOZZLE_EXPANSION_RATIO", "NOZZLE_EXIT_PRESSURE", "SAFE_CHAMMBER_PRESSURE")
    ),

    THRUST(new FormulaConfiguration("DELIVERED_THRUST_COEFFICIENT * nozzleCriticalPassageArea * CHAMBER_PRESSURE_PA")
            .withDependencies("DELIVERED_THRUST_COEFFICIENT", "CHAMBER_PRESSURE_PA")
            .withVariables(nozzleCriticalPassageArea.name())
    ),

    DELIVERED_IMPULSE(new FormulaConfiguration("(THRUST + THRUST_previous) / 2 * (timeSinceBurnStart - timeSinceBurnStart_previous)")
            .withDependencies("THRUST")
            .withVariables("THRUST_previous", "timeSinceBurnStart_previous", timeSinceBurnStart.name())
    ),

    MACH_SPEED_AT_NOZZLE_EXIT(new FormulaConfiguration("MACH_SPEED_AT_NOZZLE_EXIT_previous - 1 / 834 * (me - mef)")
            .withConstants(JSRMConstant.me, JSRMConstant.mef)
            .withVariables("MACH_SPEED_AT_NOZZLE_EXIT_previous")
    );

    private final Expression expression;
    private final Set<String> dependencies;
    // Cached because they are requested for each formula on each calculation line
    private volatile Set<Formula> dependenciesAsFormula;
    private volatile Set<String> variablesNames;
    private final String expressionAsString;

    PerformanceFormulas(FormulaConfiguration config) {

        expressionAsString = config.getFormula();
        ExpressionBuilder expressionBuilder = new ExpressionBuilder(expressionAsString);

        this.dependencies = of(config.getDependencies())
                .peek(expressionBuilder::variable)
                .collect(Collectors.toSet());

        expressionBuilder.functions(config.getFunctions());

        of(config.getConstants()).map(Enum::toString).forEach(expressionBuilder::variable);

        of(config.getVariables()).forEach(expressionBuilder::variable);

        expression = expressionBuilder.build();
    }



    @Override
    public String getName() {
        return name();
    }

    @Override
    public Expression getExpression() {
        // The enum is shared by all the simulations (and threads) and an Expression is mutable
        // (setVariables), so each caller gets its own copy.
        return new Expression(expression);
    }

    @Override
    public String getExpressionAsString() {
        return expressionAsString;
    }

    @Override
    public Set<Formula> getDependencies() {
        // computed lazily because enum constants can't be resolved in the enum constructor
        if (dependenciesAsFormula == null) {
            dependenciesAsFormula = Collections.unmodifiableSet(
                    dependencies.stream().map(PerformanceFormulas::valueOf).collect(Collectors.toSet()));
        }
        return dependenciesAsFormula;
    }

    @Override
    public Set<String> getVariablesNames() {
        if (variablesNames == null) {
            variablesNames = Collections.unmodifiableSet(expression.getVariableNames());
        }
        return variablesNames;
    }

    private static class Functions {
        private static final Function nozzleExitPressure = new NozzleExitPressureFunction();
        private static final Function safeMinValue = new SafeMinValueFunction();
    }

}
