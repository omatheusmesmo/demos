MVN := ./mvnw -B

.PHONY: test test-stock test-orders test-clicks test-retries

test:
	$(MVN) verify

test-stock:
	$(MVN) test -Dtest=StockTest

test-orders:
	$(MVN) test -Dtest=OrderQueueTest

test-clicks:
	$(MVN) test -Dtest=ClickReaderTest

test-retries:
	$(MVN) test -Dtest=RetriesTest
