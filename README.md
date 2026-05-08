# BikeStore Rabbit

Aplicación de ejemplo construida con Spring Boot y RabbitMQ para procesar pedidos de una tienda de bicicletas de forma asincrónica.

El proyecto expone una API REST que recibe confirmaciones de pedidos, las envía a una cola de RabbitMQ y luego simula el procesamiento de pagos mediante workers. Si el pago falla, RabbitMQ realiza reintentos automáticos y, al superar el límite configurado, envía el mensaje a una cola de mensajes muertos (DLQ).

## ¿Qué hace la aplicación?

- Recibe pedidos desde el endpoint `POST /orders/confirm`.
- Publica cada pedido en la cola durable `orders.main`.
- Procesa los pedidos de forma asincrónica con un worker de pagos.
- Simula fallos aleatorios en el pago para demostrar reintentos.
- Reintenta mensajes fallidos hasta 3 veces.
- Envía mensajes rechazados a la cola `orders.dlq` mediante el exchange `orders.dlx`.
- Simula el envío de email cuando el pedido queda marcado como pagado.

## Tecnologías usadas

- Java 17
- Spring Boot 3.2.5
- Spring Web
- Spring AMQP
- RabbitMQ
- Maven

## Requisitos

- Java 17 o superior
- Maven, o el wrapper incluido `mvnw`
- RabbitMQ ejecutándose localmente en el puerto por defecto `5672`

Puedes iniciar RabbitMQ con Docker:

```bash
docker run -d --name bikestore-rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```

La consola web de RabbitMQ quedará disponible en:

```text
http://localhost:15672
```

Credenciales por defecto:

```text
usuario: guest
clave: guest
```

## Ejecución

Desde la carpeta del proyecto:

```bash
./mvnw spring-boot:run
```

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

La aplicación se iniciará por defecto en:

```text
http://localhost:8080
```

## Ejemplo de uso

Enviar un pedido:

```bash
curl -X POST http://localhost:8080/orders/confirm \
  -H "Content-Type: application/json" \
  -d '{"pedidoId":"PED-001"}'
```

Respuesta esperada:

```text
Pedido PED-001 recibido correctamente.
```

En la consola de la aplicación se podrán ver eventos como:

```text
[PRODUCER] PED-001 | Event: Order sent to queue
[PAYMENT] PED-001 | Event: Processing...
[PAYMENT] PED-001 | Event: PAYMENT SUCCESSFUL
```

Si ocurre un fallo simulado, el mensaje se reintentará según la configuración de `application.properties`. Después de agotar los intentos, el mensaje será enviado a `orders.dlq`.

## Configuración de RabbitMQ

La configuración principal se encuentra en:

```text
src/main/resources/application.properties
```

Valores importantes:

```properties
spring.rabbitmq.listener.simple.retry.enabled=true
spring.rabbitmq.listener.simple.retry.max-attempts=3
spring.rabbitmq.listener.simple.retry.initial-interval=3000ms
spring.rabbitmq.listener.simple.retry.multiplier=2.0
spring.rabbitmq.listener.simple.default-requeue-rejected=false
```

## Estructura principal

```text
src/main/java/com/bikestore/bikestore_async/BikestoreAsyncApplication.java
```

Este archivo contiene:

- `BikestoreAsyncApplication`: clase principal de Spring Boot.
- `RabbitConfig`: configuración de colas, exchange, binding y conversión JSON.
- `OrderRequest`: modelo del pedido.
- `OrderProducer`: controlador REST que publica pedidos en RabbitMQ.
- `PaymentWorker`: consumidor que procesa pagos.
- `EmailWorker`: consumidor que simula el envío de email.

## Pruebas

Ejecutar los tests:

```bash
./mvnw test
```

En Windows:

```powershell
.\mvnw.cmd test
```
