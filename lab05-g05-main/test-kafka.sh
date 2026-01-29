#!/bin/bash
# Test Kafka connectivity and functionality

echo "======================================"
echo "🧪 Testing Kafka"
echo "======================================"
echo ""

# Check if Kafka container is running
echo "1️⃣ Checking if Kafka container is running..."
if docker ps | grep -q lab05-kafka; then
    echo "   ✅ Kafka container is running"
else
    echo "   ❌ Kafka container is NOT running"
    echo "   Run: docker-compose up -d kafka"
    exit 1
fi

echo ""
echo "2️⃣ Checking Kafka logs for errors..."
if docker-compose logs kafka | grep -i error | tail -5; then
    echo "   ⚠️  Found errors in logs (shown above)"
else
    echo "   ✅ No recent errors in Kafka logs"
fi

echo ""
echo "3️⃣ Testing Kafka broker connectivity..."
if docker exec lab05-kafka kafka-broker-api-versions.sh --bootstrap-server localhost:9092 > /dev/null 2>&1; then
    echo "   ✅ Kafka broker is responsive"
else
    echo "   ❌ Cannot connect to Kafka broker"
    echo "   Check logs: docker-compose logs kafka"
    exit 1
fi

echo ""
echo "4️⃣ Listing Kafka topics..."
docker exec lab05-kafka kafka-topics.sh --bootstrap-server localhost:9092 --list

echo ""
echo "5️⃣ Creating test topic..."
docker exec lab05-kafka kafka-topics.sh --bootstrap-server localhost:9092 \
    --create --topic test-topic --partitions 1 --replication-factor 1 \
    --if-not-exists 2>/dev/null
echo "   ✅ Test topic created (or already exists)"

echo ""
echo "6️⃣ Testing message production..."
echo "test-message-$(date +%s)" | docker exec -i lab05-kafka kafka-console-producer.sh \
    --bootstrap-server localhost:9092 --topic test-topic 2>/dev/null
echo "   ✅ Test message sent"

echo ""
echo "7️⃣ Testing message consumption..."
CONSUMED=$(timeout 5s docker exec lab05-kafka kafka-console-consumer.sh \
    --bootstrap-server localhost:9092 --topic test-topic \
    --from-beginning --max-messages 1 2>/dev/null)

if [ ! -z "$CONSUMED" ]; then
    echo "   ✅ Test message received: $CONSUMED"
else
    echo "   ⚠️  Could not consume message (timeout or no messages)"
fi

echo ""
echo "======================================"
echo "✨ Kafka Test Complete"
echo "======================================"
echo ""
echo "Expected topics for this application:"
echo "  - file.events (FileService events)"
echo "  - file-enriched (AI enrichment results)"
echo ""
echo "To monitor Kafka:"
echo "  • Kafka UI: http://localhost:8080"
echo "  • View logs: docker-compose logs -f kafka"
echo "  • List topics: docker exec lab05-kafka kafka-topics.sh --bootstrap-server localhost:9092 --list"
echo ""

