# Entry point for every task of the demo. LAB is the name of a folder in labs/.
LAB ?= swing
MODE ?= jvm
RUNS ?= 10
JAVA ?= $(if $(JAVA_HOME),$(JAVA_HOME)/bin/java,java)
JAR = $(firstword $(wildcard labs/$(LAB)/target/quarkus-app/quarkus-run.jar labs/$(LAB)/target/app.jar))

.PHONY: test run preferences benchmark pictures verbosity

test:
	./mvnw -B verify
	cd labs/compose && ./gradlew assemble

run:
	@test -n "$(JAR)" || { echo "run 'make test' first"; exit 2; }
	cd labs/$(LAB) && $(JAVA) -Xmx256m -jar $(abspath $(JAR))

preferences:
	scripts/preferences.sh $(LAB)

benchmark:
	python3 benchmark/measure.py --runs $(RUNS) --mode $(MODE) --out benchmark/results.json

pictures:
	python3 benchmark/measure.py --picture docs

verbosity:
	python3 benchmark/verbosity.py benchmark/verbosity.json
