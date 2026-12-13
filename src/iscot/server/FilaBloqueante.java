package iscot.server;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Fila bloqueante genérica implementada com cadeados explícitos (ReentrantLock)
 * e variáveis condicionais (Condition) para coordenar produtores e consumidores.
 */
public class FilaBloqueante<E> {

	private final Queue<E> queue = new LinkedList<E>();
	private final Lock lock = new ReentrantLock();
	private final Condition notEmpty = lock.newCondition();
	private final Condition notFull = lock.newCondition();
	private final int capacity;

	// Flag para terminar operações bloqueadas em shutdown()
	private volatile boolean closed = false;

	public FilaBloqueante(int capacity) {
		if (capacity <= 0) {
			throw new IllegalArgumentException("A capacidade da fila deve ser maior que zero.");
		}
		this.capacity = capacity;
	}

	public void put(E elem) throws InterruptedException {
		lock.lock();
		try {
			while (queue.size() == capacity && !closed) {
				notFull.await();
			}
			if (closed) {
				throw new InterruptedException("Fila fechada");
			}
			queue.add(elem);
			notEmpty.signalAll();
		} finally {
			lock.unlock();
		}
	}

	public E take() throws InterruptedException {
		lock.lock();
		try {
			while (queue.isEmpty() && !closed) {
				notEmpty.await();
			}
			if (queue.isEmpty() && closed) {
				return null;
			}
			E elem = queue.poll();
			notFull.signalAll();
			return elem;
		} finally {
			lock.unlock();
		}
	}

	/**
	 * Devolve a cabeça SEM remover. Bloqueia se vazia.
	 * Devolve null se a fila for fechada.
	 */
	public E peek() throws InterruptedException {
		lock.lock();
		try {
			while (queue.isEmpty() && !closed) {
				notEmpty.await();
			}
			return queue.peek();
		} finally {
			lock.unlock();
		}
	}

	public int size() {
		lock.lock();
		try {
			return queue.size();
		} finally {
			lock.unlock();
		}
	}

	/**
	 * Fecha a fila: acorda todas as threads bloqueadas e faz com que
	 * put/take/peek terminem (com exceção ou null).
	 */
	public void shutdown() {
		lock.lock();
		try {
			closed = true;
			notEmpty.signalAll();
			notFull.signalAll();
		} finally {
			lock.unlock();
		}
	}
}