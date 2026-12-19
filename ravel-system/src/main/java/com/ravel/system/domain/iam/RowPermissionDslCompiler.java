package com.ravel.system.domain.iam;

import java.math.BigDecimal;
import java.util.*;

/**
 * Compiles the fixed row-permission DSL into a parameterized SQL predicate.
 * Supported syntax uses identifiers, comparison operators, AND/OR, IN and
 * parentheses. Values are always bound parameters.
 */
public final class RowPermissionDslCompiler {
    private final Set<String> allowedColumns;

    public RowPermissionDslCompiler(Set<String> allowedColumns) {
        this.allowedColumns = Set.copyOf(Objects.requireNonNull(allowedColumns, "allowedColumns"));
    }

    public SqlPredicate compile(String expression, Map<String, ?> context) {
        Parser parser = new Parser(expression, context == null ? Map.of() : context);
        String sql = parser.parseExpression();
        parser.expect(TokenType.END);
        return new SqlPredicate(sql, parser.parameters);
    }

    private enum TokenType {
        IDENT, STRING, NUMBER, BOOLEAN, NULL, PARAMETER, AND, OR, IN,
        EQUALS, NOT_EQUALS, GREATER_THAN, GREATER_OR_EQUALS, LESS_THAN, LESS_OR_EQUALS,
        LEFT_PAREN, RIGHT_PAREN, COMMA, END
    }

    private record Token(TokenType type, String text) {
    }

    private static final class Lexer {
        private final String input;
        private final List<Token> tokens = new ArrayList<>();
        private int index;

        private Lexer(String input) {
            this.input = input;
        }

        private List<Token> tokenize() {
            while (index < input.length()) {
                char current = input.charAt(index);
                if (Character.isWhitespace(current)) {
                    index++;
                    continue;
                }
                if (current == '\'') {
                    tokens.add(new Token(TokenType.STRING, readString()));
                    continue;
                }
                if (current == ':') {
                    index++;
                    tokens.add(new Token(TokenType.PARAMETER, readIdentifier("parameter")));
                    continue;
                }
                if (Character.isLetter(current) || current == '_') {
                    String word = readIdentifier("identifier");
                    String normalized = word.toLowerCase(Locale.ROOT);
                    TokenType type = switch (normalized) {
                        case "and" -> TokenType.AND;
                        case "or" -> TokenType.OR;
                        case "in" -> TokenType.IN;
                        case "true", "false" -> TokenType.BOOLEAN;
                        case "null" -> TokenType.NULL;
                        default -> TokenType.IDENT;
                    };
                    tokens.add(new Token(type, type == TokenType.IDENT ? word : normalized));
                    continue;
                }
                if (Character.isDigit(current) || current == '-') {
                    tokens.add(new Token(TokenType.NUMBER, readNumber()));
                    continue;
                }
                String operator = input.substring(index, Math.min(index + 2, input.length()));
                if (operator.equals(">=") || operator.equals("<=") || operator.equals("!=") || operator.equals("==")) {
                    index += 2;
                    tokens.add(new Token(switch (operator) {
                        case ">=" -> TokenType.GREATER_OR_EQUALS;
                        case "<=" -> TokenType.LESS_OR_EQUALS;
                        case "!=" -> TokenType.NOT_EQUALS;
                        default -> TokenType.EQUALS;
                    }, operator));
                    continue;
                }
                switch (current) {
                    case '>' -> tokens.add(new Token(TokenType.GREATER_THAN, ">"));
                    case '<' -> tokens.add(new Token(TokenType.LESS_THAN, "<"));
                    case '(' -> tokens.add(new Token(TokenType.LEFT_PAREN, "("));
                    case ')' -> tokens.add(new Token(TokenType.RIGHT_PAREN, ")"));
                    case ',' -> tokens.add(new Token(TokenType.COMMA, ","));
                    default -> throw new IllegalArgumentException("Unsupported DSL character: " + current);
                }
                index++;
            }
            tokens.add(new Token(TokenType.END, ""));
            return tokens;
        }

        private String readString() {
            index++;
            StringBuilder value = new StringBuilder();
            while (index < input.length()) {
                char current = input.charAt(index++);
                if (current == '\'') {
                    if (index < input.length() && input.charAt(index) == '\'') {
                        value.append('\'');
                        index++;
                    } else {
                        return value.toString();
                    }
                } else {
                    value.append(current);
                }
            }
            throw new IllegalArgumentException("Unterminated DSL string");
        }

        private String readIdentifier(String kind) {
            int start = index;
            while (index < input.length()) {
                char current = input.charAt(index);
                if (!Character.isLetterOrDigit(current) && current != '_' && current != '.') break;
                index++;
            }
            if (start == index) {
                throw new IllegalArgumentException("Invalid DSL " + kind);
            }
            return input.substring(start, index);
        }

        private String readNumber() {
            int start = index;
            if (input.charAt(index) == '-') index++;
            while (index < input.length() && (Character.isDigit(input.charAt(index)) || input.charAt(index) == '.'))
                index++;
            return input.substring(start, index);
        }
    }

    private final class Parser {
        private final List<Token> tokens;
        private final Map<String, ?> context;
        private final Map<String, Object> parameters = new LinkedHashMap<>();
        private int position;
        private int parameterIndex;

        private Parser(String expression, Map<String, ?> context) {
            if (expression == null || expression.isBlank() || expression.length() > 4000) {
                throw new IllegalArgumentException("DSL expression is invalid");
            }
            this.tokens = new Lexer(expression).tokenize();
            this.context = context;
        }

        private String parseExpression() {
            return parseOr();
        }

        private String parseOr() {
            String value = parseAnd();
            while (match(TokenType.OR)) {
                value = "(" + value + " OR " + parseAnd() + ")";
            }
            return value;
        }

        private String parseAnd() {
            String value = parsePrimary();
            while (match(TokenType.AND)) {
                value = "(" + value + " AND " + parsePrimary() + ")";
            }
            return value;
        }

        private String parsePrimary() {
            if (match(TokenType.LEFT_PAREN)) {
                String value = "(" + parseExpression() + ")";
                expect(TokenType.RIGHT_PAREN);
                return value;
            }
            return parseComparison();
        }

        private String parseComparison() {
            Token column = expect(TokenType.IDENT);
            if (!allowedColumns.contains(column.text)) {
                throw new IllegalArgumentException("Column is not allowlisted: " + column.text);
            }
            Token operator = next();
            if (operator.type == TokenType.IN) {
                expect(TokenType.LEFT_PAREN);
                List<String> values = new ArrayList<>();
                values.add(bindValue(parseValue()));
                while (match(TokenType.COMMA)) {
                    values.add(bindValue(parseValue()));
                }
                expect(TokenType.RIGHT_PAREN);
                return column.text + " IN (" + String.join(", ", values) + ")";
            }
            String sqlOperator = switch (operator.type) {
                case EQUALS -> "=";
                case NOT_EQUALS -> "<>";
                case GREATER_THAN -> ">";
                case GREATER_OR_EQUALS -> ">=";
                case LESS_THAN -> "<";
                case LESS_OR_EQUALS -> "<=";
                default -> throw new IllegalArgumentException("Unsupported comparison operator");
            };
            Object value = parseValue();
            if (value == null) {
                if ("=".equals(sqlOperator)) return column.text + " IS NULL";
                if ("<>".equals(sqlOperator)) return column.text + " IS NOT NULL";
                throw new IllegalArgumentException("NULL only supports equality comparisons");
            }
            return column.text + " " + sqlOperator + " " + bindValue(value);
        }

        private Object parseValue() {
            Token token = next();
            return switch (token.type) {
                case STRING -> token.text;
                case NUMBER -> parseNumber(token.text);
                case BOOLEAN -> Boolean.valueOf(token.text);
                case NULL -> null;
                case PARAMETER -> {
                    if (!context.containsKey(token.text)) {
                        throw new IllegalArgumentException("Missing DSL parameter: " + token.text);
                    }
                    yield context.get(token.text);
                }
                default -> throw new IllegalArgumentException("Expected a DSL value");
            };
        }

        private String bindValue(Object value) {
            String name = "p" + parameterIndex++;
            parameters.put(name, value);
            return ":" + name;
        }

        private Number parseNumber(String text) {
            try {
                return text.contains(".") ? new BigDecimal(text) : Long.valueOf(text);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid numeric DSL value", exception);
            }
        }

        private boolean match(TokenType type) {
            if (peek().type == type) {
                position++;
                return true;
            }
            return false;
        }

        private Token expect(TokenType type) {
            Token token = next();
            if (token.type != type) {
                throw new IllegalArgumentException("Expected " + type + " but found " + token.text);
            }
            return token;
        }

        private Token next() {
            if (position >= tokens.size()) {
                return new Token(TokenType.END, "");
            }
            return tokens.get(position++);
        }

        private Token peek() {
            if (position >= tokens.size()) {
                return new Token(TokenType.END, "");
            }
            return tokens.get(position);
        }
    }
}
