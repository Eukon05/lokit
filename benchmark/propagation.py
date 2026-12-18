import getopt
import requests
import statistics
import sys
import time
import urllib3

urllib3.disable_warnings(urllib3.exceptions.InsecureRequestWarning)

REQUEST_TIMEOUT = 5
PROPAGATION_TIMEOUT = 30

args = sys.argv[1:]
options = "u:j:t:c:"
long_options = ["url=", "jwt=", "token=", "card="]

url = ""
jwt = ""
token = ""
card = ""

try:
    arguments, values = getopt.getopt(args, options, long_options)
    for currentArg, currentVal in arguments:
        if currentArg in ("-u", "--url"):
            url = currentVal
        elif currentArg in ("-j", "--jwt"):
            jwt = currentVal
        elif currentArg in ("-t", "--token"):
            token = currentVal
        elif currentArg in ("-c", "--card"):
            card = currentVal
except getopt.error as err:
    print(str(err))
    exit(-1)

decision = True
expected = False

results = []

for i in range(0, 20):
    action = "enable" if expected else "disable"

    start = time.time()
    deadline = start + PROPAGATION_TIMEOUT

    response = requests.post(
        f"https://{url}:8081/api/v1/card/{card}/{action}",
        headers={"Authorization": f"Bearer {jwt}"},
        verify=False,
        timeout=REQUEST_TIMEOUT,
    )
    response.raise_for_status()

    while time.time() < deadline:
        response = requests.post(
            f"http://{url}:8080/api/v1/decision",
            json={"cardId": card},
            headers={"Authorization": f"Bearer {token}"},
            timeout=REQUEST_TIMEOUT,
        )
        response.raise_for_status()
        payload = response.json()

        decision = payload["decision"]
        if decision == expected:
            break

    else:
        raise TimeoutError(
            f"Decision did not become {expected} within {PROPAGATION_TIMEOUT} seconds"
        )

    stop = time.time()
    results.append(round((stop - start) * 1000, 2))

    expected = not expected

print("Measurements:")
print(results)

print(f"Average: {round(statistics.mean(results), 2)}")
print(f"Median: {round(statistics.median(results), 2)}")
print(f"P95: {round(statistics.quantiles(results, n=100, method='inclusive')[94], 2)}")
print(f"Minimum: {min(results)}")
print(f"Maximum: {max(results)}")
