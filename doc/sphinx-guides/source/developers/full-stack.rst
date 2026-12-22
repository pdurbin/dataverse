======================
Full-Stack Development
======================

A feature in the modern Dataverse user interface usually touches three repositories:

- `dataverse <https://github.com/IQSS/dataverse>`_ (this repo): the backend and its API.
- `dataverse-client-javascript <https://github.com/IQSS/dataverse-client-javascript>`_: a TypeScript client that wraps the API in "use cases".
- `dataverse-frontend <https://github.com/IQSS/dataverse-frontend>`_: the React single page application (SPA), which calls the API only through the client.

We encourage developers to carry a change through all three: add the API endpoint, wrap it in the client, and use it in the frontend. This page shows how to run that whole loop on your own computer, before anything is pushed to GitHub.

.. contents:: |toctitle|
	:local:

.. _full-stack-dev-setup:

Setup
-----

Clone all three repositories side by side, for example:

.. code-block:: text

  ~/github/iqss/dataverse
  ~/github/iqss/dataverse-client-javascript
  ~/github/iqss/dataverse-frontend

You need:

- Java 21, Maven and Docker for the backend (see :doc:`dev-environment`).
- Node.js 22 and npm 10 for the client and the frontend.
- For the frontend, an ``.npmrc`` with a GitHub token so it can install packages from the GitHub registry. See the frontend's `DEVELOPER_GUIDE.md <https://github.com/IQSS/dataverse-frontend/blob/develop/DEVELOPER_GUIDE.md>`_.

Then install dependencies with ``npm ci`` in both JavaScript repos, and build the frontend's design system once with ``cd packages/design-system && npm run build``.

.. _full-stack-dev-run:

Run the Stack
-------------

Start the backend with the :ref:`container-dev-quickstart`, from your ``dataverse`` branch:

``mvn -Pct clean package docker:run``

Then start the frontend from ``dataverse-frontend``:

``npm start -- --host``

You can now use:

- The API at http://localhost:8080/api (for example, http://localhost:8080/api/info/version).
- The modern UI at http://localhost:8000/modern (username ``dataverseAdmin``, password ``admin1``).

To pick up backend changes, stop the containers (Ctrl-C, or ``mvn -Pct docker:stop`` if you started them in the background) and run the ``mvn`` command again. Your data in ``docker-dev-volumes`` is kept. See :doc:`/container/dev-usage` for more.

.. _full-stack-dev-walkthrough:

Walkthrough: Adding an Endpoint All the Way to the UI
-----------------------------------------------------

As an example, imagine adding ``GET /api/info/fun``, which returns a funny quote, and showing that quote at the bottom of every page in the modern UI.

1. Backend: Add the Endpoint
~~~~~~~~~~~~~~~~~~~~~~~~~~~~

In ``dataverse``:

- Add the endpoint to the right resource class in ``src/main/java/edu/harvard/iq/dataverse/api``, here ``Info.java``, with OpenAPI annotations (see :doc:`api-design`).
- Add a REST Assured test to the matching ``*IT`` class, here ``InfoIT.java`` (see :doc:`testing`).
- Document the endpoint in the API Guide, here :doc:`/api/native-api`.
- Add a release note snippet (see :ref:`writing-release-note-snippets`).

Rebuild and restart the backend as above, then try the endpoint:

``curl http://localhost:8080/api/info/fun``

Run the integration test against your running backend:

``mvn test -Dtest=InfoIT#testGetFun``

2. Client: Wrap the Endpoint in a Use Case
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

In ``dataverse-client-javascript``, follow the recipe in its `AGENTS.md <https://github.com/IQSS/dataverse-client-javascript/blob/develop/AGENTS.md>`_: model, repository interface and implementation, use case class, wiring in the domain's ``index.ts``, unit and integration tests, ``docs/useCases.md`` and ``CHANGELOG.md``. For this example, that is a ``getFunQuote`` use case in the ``info`` domain.

Unit tests need nothing running:

``npm run test:unit``

By default, the client's integration tests start their own Dataverse in Docker. To run them against the backend you already have running instead, which is the backend with your new endpoint, set ``SKIP_CONTAINERS=true``. Use ``-t`` to run only the tests you are working on:

``SKIP_CONTAINERS=true npx jest -c jest.config.integration.ts test/integration/info -t getFunQuote``

Both setups publish Dataverse on port 8080, so only one of them can run at a time.

Finally, build the client with ``npm run build``.

3. Frontend: Use the Unreleased Client
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

The frontend depends on a published version of the client, from the GitHub package registry. To try your unreleased client, pack it and install the package into the frontend without saving it:

.. code-block:: bash

  cd dataverse-client-javascript
  npm run build
  npm pack --pack-destination /tmp
  cd ../dataverse-frontend
  npm install --no-save /tmp/iqss-dataverse-client-javascript-*.tgz

Because of ``--no-save``, ``package.json`` and ``package-lock.json`` don't change. Run ``npm ci`` to go back to the released client.

Then restart the frontend (``npm start -- --host``). Vite bundles dependencies only when it starts, so a frontend that was already running keeps serving the old client.

Do not use ``npm link`` for this. Vite does not bundle a symlinked package the way it bundles an installed one, and the app fails in the browser with an error like ``does not provide an export named 'ApiConfig'``.

Now make the frontend change. In this example, that means:

- Add a method to the ``DataverseInfoRepository`` interface and to its implementation, which calls the new use case.
- Add the method to the mock repositories used by Storybook.
- Add a hook, and show the quote in the footer.
- Add a Cypress component test.

Plan for a backend that doesn't have your endpoint yet: an installation running an older release should still render the page.

Check the result at http://localhost:8000/modern, and run the component tests:

``npx cypress run --component --spec tests/component/sections/layout/footer/Footer.spec.tsx``

.. _full-stack-dev-pull-requests:

Pull Requests
-------------

When the whole loop works locally, open a pull request in each repository and link them to each other. The backend pull request comes first: the client's pull request lists it under "Related Dataverse PRs", and the frontend's pull request needs a client release, or the prerelease package that the client's CI publishes, before it can be merged.

Every backend pull request also gets a preview Docker image, so reviewers can run the client's integration tests against it before it is merged. See "Finding the API spec for a new use case" in the client's `AGENTS.md <https://github.com/IQSS/dataverse-client-javascript/blob/develop/AGENTS.md>`_.
