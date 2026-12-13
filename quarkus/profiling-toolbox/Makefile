MVN := ./mvnw -B

.PHONY: help test package setup run stop profile bench measure jmh horreum clean

help:
	@echo "Profiling Toolbox"
	@echo ""
	@echo "  make test              Run the endpoint tests"
	@echo "  make package           Build the runnable jar"
	@echo "  make setup             Install async-profiler under .tools if needed"
	@echo "  make run               Start the packaged application in the background"
	@echo "  make stop              Stop the background application"
	@echo "  make profile TOOL=all  Generate artifacts for cpu, alloc, lock, jfr and heap"
	@echo "  make bench             Hyperfoil load with the shared repository tooling"
	@echo "  make measure TOOL=...  ttfr, startup, memory, pidstat or rss"
	@echo "  make jmh PROFILE=jfr   JMH microbenchmark, optional jfr or async profile"
	@echo "  make horreum FILE=...  Upload a result JSON to Horreum"
	@echo "  make clean             Remove target and artifacts"

test:
	$(MVN) verify

package:
	$(MVN) package -DskipTests

setup:
	bash scripts/setup.sh

run: package setup
	@mkdir -p artifacts
	@java -jar target/quarkus-app/quarkus-run.jar > artifacts/app.log 2>&1 & echo $$! > artifacts/app.pid
	@bash -c 'source scripts/common.sh && wait_for_app'
	@echo "Application running at http://localhost:8080"

stop:
	@if [ -f artifacts/app.pid ]; then kill $$(cat artifacts/app.pid) 2>/dev/null || true; rm artifacts/app.pid; fi

profile:
	@bash scripts/profile.sh $(TOOL)

bench:
	@bash scripts/bench.sh

measure:
	@bash scripts/measure.sh $(TOOL)

jmh:
	@bash scripts/jmh.sh $(PROFILE)

horreum:
	@bash scripts/horreum.sh $(FILE)

clean:
	rm -rf target artifacts .tools
