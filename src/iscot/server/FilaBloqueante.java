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

	// Estrutura FIFO (First-In, First-Out) onde os eventos ficam armazenados
	private final Queue<E> queue = new LinkedList<E>();

	// Cadeado explícito para garantir exclusão mútua no acesso à fila
	private final Lock lock = new ReentrantLock();

	// Variável condicional onde os consumidores (threads que leem) esperam quando a fila está vazia
	private final Condition notEmpty = lock.newCondition();

	// Variável condicional onde os produtores (sensores/decisores) esperam quando a fila está cheia
	private final Condition notFull = lock.newCondition();

	// Limite máximo de eventos que a fila pode guardar em simultâneo
	private final int capacity;

	public FilaBloqueante(int capacity) {
		if (capacity <= 0) {
			throw new IllegalArgumentException("A capacidade da fila deve ser maior que zero.");
		}
		this.capacity = capacity;
	}

	/**
	 * Insere um elemento no fim da fila (operação dos Produtores).
	 * Se a fila estiver cheia, a thread fica bloqueada até haver espaço livre.
	 */
	public void put(E elem) throws InterruptedException {
		// 1. Adquire o cadeado antes de ler ou alterar a fila
		lock.lock();
		try {
			// 2. Usa-se 'while' (e não 'if') para reavaliar a condição caso a thread acorde
			// de forma espúria ou outra thread ocupe a vaga primeiro
			while (queue.size() == capacity) {
				// Liberta temporariamente o lock e adormece na fila de espera 'notFull'
				notFull.await();
			}

			// 3. Há espaço disponível: insere o evento na fila
			queue.add(elem);

			// 4. Acorda eventuais threads consumidoras que estavam à espera que houvesse dados
			notEmpty.signalAll();
		} finally {
			// 5. O bloco 'finally' garante que o cadeado é SEMPRE libertado,
			// mesmo que ocorra uma InterruptedException
			lock.unlock();
		}
	}

	/**
	 * Retira e devolve o elemento à cabeça da fila (operação dos Consumidores).
	 * Se a fila estiver vazia, a thread fica bloqueada até chegar um novo evento.
	 */
	public E take() throws InterruptedException {
		// 1. Adquire o cadeado para acesso exclusivo à fila
		lock.lock();
		try {
			// 2. Enquanto não houver eventos na fila, a thread espera na condição 'notEmpty'
			while (queue.isEmpty()) {
				notEmpty.await();
			}

			// 3. Retira o evento mais antigo (cabeça da fila)
			E elem = queue.poll();

			// 4. Como abriu uma vaga na fila, avisa eventuais produtores bloqueados em 'notFull'
			notFull.signalAll();

			return elem;
		} finally {
			// 5. Liberta sempre o cadeado ao sair do método
			lock.unlock();
		}
	}

	/**
	 * Devolve o elemento à cabeça da fila SEM o remover (usado pelo upgradeFilaB).
	 * Bloqueia em 'notEmpty' se a fila estiver vazia.
	 */
	public E peek() throws InterruptedException {
		lock.lock();
		try {
			while (queue.isEmpty()) {
				notEmpty.await();
			}
			return queue.peek();
		} finally {
			lock.unlock();
		}
	}

	/**
	 * Devolve o número atual de elementos na fila de forma segura (thread-safe).
	 */
	public int size() {
		lock.lock();
		try {
			return queue.size();
		} finally {
			lock.unlock();
		}
	}
}