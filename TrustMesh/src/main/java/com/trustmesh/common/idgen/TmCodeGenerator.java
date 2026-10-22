package com.trustmesh.common.idgen;

import java.lang.reflect.Member;
import java.security.SecureRandom;
import java.util.EnumSet;

import org.hibernate.FlushMode;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import org.hibernate.generator.GeneratorCreationContext;

public class TmCodeGenerator implements BeforeExecutionGenerator {

    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private static final SecureRandom RANDOM = new SecureRandom();

    private final String prefix;
    private final int digits;
    private final int maxAttempts;
    private final long bound;
    private final String entityClassName;
    private final String propertyName;

    public TmCodeGenerator(TmCode config, Member member, GeneratorCreationContext context) {
        this(config.prefix(), config.digits(), config.maxAttempts(),
             member.getDeclaringClass().getName(), member.getName());
    }

    TmCodeGenerator(String prefix, int digits, int maxAttempts, String entityClassName, String propertyName) {
        if (digits < 6 || digits > 15) {
            throw new IllegalArgumentException("@TmCode digits must be between 6 and 15");
        }
        this.prefix = prefix;
        this.digits = digits;
        this.maxAttempts = maxAttempts;
        this.bound = (long) Math.pow(10, digits);
        this.entityClassName = entityClassName;
        this.propertyName = propertyName;
    }

    @Override
    public EnumSet<EventType> getEventTypes() {
        return EnumSet.of(EventType.INSERT);
    }

    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner,
                           Object currentValue, EventType eventType) {
        if (currentValue != null) {
            return currentValue;
        }
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String candidate = prefix + "-" + String.format("%0" + digits + "d", RANDOM.nextLong(bound));
            if (!exists(session, candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique TM code after " + maxAttempts + " attempts");
    }

    protected boolean exists(SharedSessionContractImplementor session, String candidate) {
        @SuppressWarnings("deprecation")
		Long count = session
                .createQuery("select count(e) from " + entityClassName + " e where e." + propertyName + " = :code", Long.class)
                .setParameter("code", candidate)
                .setHibernateFlushMode(FlushMode.MANUAL)
                .getSingleResult();
        return count > 0;
    }
}