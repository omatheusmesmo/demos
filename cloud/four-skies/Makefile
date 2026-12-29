MVN := ./mvnw -B

.PHONY: test up stage down

# IMAGE=floci/floci:latest make test-aws runs the contract of one cloud against another emulator release.
test:
	$(MVN) verify

test-%:
	$(MVN) verify -pl $* -am $(if $(IMAGE),-Dfloci.image=$(IMAGE))

up:
	docker compose up -d --wait

stage: up
	$(MVN) -q package -DskipTests
	scripts/stage.sh

down:
	docker compose down
