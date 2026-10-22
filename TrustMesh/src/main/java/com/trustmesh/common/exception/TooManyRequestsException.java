package com.trustmesh.common.exception;

public class TooManyRequestsException extends RuntimeException {

    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public TooManyRequestsException() {
        super("Too many requests");
    }

    public TooManyRequestsException(String message) {
        super(message);
    }
}