LAB ?= access
MVN := ./mvnw -B -pl labs/$(LAB)
CODE := labs/$(LAB)/src/main/java/dev/omatheusmesmo/demo/mutation

ifeq ($(LAB),transaction)
RULE := @Transactional
SOURCE := $(CODE)/TransferService.java
else
RULE := @RolesAllowed
SOURCE := $(CODE)/OrderResource.java
endif

.PHONY: help test mutants dev delete-rule missing-test reset story clean

help:
	@echo "Mutation Testing"
	@echo ""
	@echo "  LAB=access (default) or LAB=transaction"
	@echo ""
	@echo "  make test          Run the tests, without mutants"
	@echo "  make mutants       Run the tests with the mutants"
	@echo "  make dev           Start dev mode: m runs the mutants, d opens the Dev UI"
	@echo "  make delete-rule   Delete the rule of the lab: @RolesAllowed or @Transactional"
	@echo "  make missing-test  Add the test that notices"
	@echo "  make reset         Discard every change under labs/"
	@echo "  make story         Rehearse the three acts on copies and check their results"
	@echo "  make clean         Remove target"

test:
	$(MVN) verify

mutants:
	$(MVN) test -Dquarkus.mutation-testing.enabled=true

dev:
	./mvnw -pl labs/$(LAB) quarkus:dev

delete-rule:
	sed -i.bak '/^ *$(RULE)/d' $(SOURCE)
	@rm -f $(SOURCE).bak

missing-test:
	patch -p1 < scripts/missing-test-$(LAB).patch

reset:
	git checkout -- labs

story:
	@bash scripts/story.sh

clean:
	rm -rf target labs/*/target
