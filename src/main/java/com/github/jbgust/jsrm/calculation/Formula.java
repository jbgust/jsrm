package com.github.jbgust.jsrm.calculation;

import net.objecthunter.exp4j.Expression;

import java.util.Set;

public interface Formula {

    String PREVIOUS_VARIABLE_SUFFIX = "_previous";

    String getName();

    /**
     * @return an Expression that can be used (setVariables / evaluate) by the caller only:
     * implementations shared between simulations must return a new instance
     */
    Expression getExpression();

    String getExpressionAsString();

    Set<Formula> getDependencies();

    Set<String> getVariablesNames();

}
