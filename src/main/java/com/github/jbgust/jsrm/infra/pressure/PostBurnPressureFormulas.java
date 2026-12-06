package com.github.jbgust.jsrm.infra.pressure;

import com.github.jbgust.jsrm.infra.FormulaConfiguration;
import com.github.jbgust.jsrm.calculation.Formula;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.github.jbgust.jsrm.infra.JSRMConstant.*;
import static java.util.stream.Stream.of;


public enum PostBurnPressureFormulas implements Formula {

    POST_BURN_TIME_SINCE_BURN_STARTS(new FormulaConfiguration("POST_BURN_TIME_SINCE_BURN_STARTS_previous + tbinc")
            .withConstants(tbinc)
            .withVariables("POST_BURN_TIME_SINCE_BURN_STARTS_previous")),

    POST_BURN_CHAMBER_PRESSURE_MPA(new FormulaConfiguration("pbout*exp(-rat*to*astarf*(POST_BURN_TIME_SINCE_BURN_STARTS-tbout)/vc*1000000000/cstar)")
            .withDependencies("POST_BURN_TIME_SINCE_BURN_STARTS")
            .withConstants(pbout, rat, to, astarf, tbout, vc, cstar)),

    POST_BURN_ABSOLUTE_CHAMBER_PRESSURE(new FormulaConfiguration("POST_BURN_CHAMBER_PRESSURE_MPA-patm")
            .withDependencies("POST_BURN_CHAMBER_PRESSURE_MPA")
            .withConstants(patm)),

    POST_BURN_ABSOLUTE_CHAMBER_PRESSURE_PSIG(new FormulaConfiguration("POST_BURN_ABSOLUTE_CHAMBER_PRESSURE*1000000/6895")
            .withDependencies("POST_BURN_ABSOLUTE_CHAMBER_PRESSURE"));

    private final Expression expression;
    private final Set<String> dependencies;
    // Cached because they are requested for each formula on each calculation line
    private volatile Set<Formula> dependenciesAsFormula;
    private volatile Set<String> variablesNames;
    private final String expressionAsString;

    PostBurnPressureFormulas(FormulaConfiguration config) {

        expressionAsString = config.getFormula();
        ExpressionBuilder expressionBuilder = new ExpressionBuilder(expressionAsString);

        this.dependencies = of(config.getDependencies())
                .peek(expressionBuilder::variable)
                .collect(Collectors.toSet());

        expressionBuilder.functions(config.getFunctions());

        Stream.of(config.getConstants()).map(Enum::toString).forEach(expressionBuilder::variable);

        of(config.getVariables()).forEach(expressionBuilder::variable);

        expression = expressionBuilder.build();
    }

    @Override
    public String getName() {
        return name();
    }

    @Override
    public String getExpressionAsString() {
        return expressionAsString;
    }

    @Override
    public Expression getExpression() {
        // The enum is shared by all the simulations (and threads) and an Expression is mutable
        // (setVariables), so each caller gets its own copy.
        return new Expression(expression);
    }

    @Override
    public Set<Formula> getDependencies() {
        // computed lazily because enum constants can't be resolved in the enum constructor
        if (dependenciesAsFormula == null) {
            dependenciesAsFormula = Collections.unmodifiableSet(
                    dependencies.stream().map(PostBurnPressureFormulas::valueOf).collect(Collectors.toSet()));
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


}
