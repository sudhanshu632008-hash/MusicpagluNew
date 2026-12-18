#pragma once

#include <atomic>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <type_traits>

namespace musicpaglu::audio {

template <typename T, std::size_t Capacity>
class LockFreeRingBuffer {
    static_assert((Capacity & (Capacity - 1)) == 0 && Capacity >= 2,
                  "Capacity must be a power of two >= 2");
    static_assert(std::is_trivially_copyable_v<T>,
                  "Element type must be trivially copyable for lock-free audio I/O");

public:
    LockFreeRingBuffer() noexcept = default;

    void reset() noexcept {
        read_index_.store(0, std::memory_order_relaxed);
        write_index_.store(0, std::memory_order_relaxed);
    }

    std::size_t capacity() const noexcept { return Capacity; }

    std::size_t available_to_read() const noexcept {
        const std::size_t write = write_index_.load(std::memory_order_acquire);
        const std::size_t read = read_index_.load(std::memory_order_relaxed);
        return write - read;
    }

    std::size_t available_to_write() const noexcept {
        return Capacity - available_to_read();
    }

    std::size_t push(const T* data, std::size_t count) noexcept {
        if (!data || count == 0) return 0;
        const std::size_t write = write_index_.load(std::memory_order_relaxed);
        const std::size_t read = read_index_.load(std::memory_order_acquire);
        const std::size_t free_slots = Capacity - (write - read);
        const std::size_t to_write = count < free_slots ? count : free_slots;
        if (to_write == 0) return 0;

        const std::size_t start = write & kMask;
        const std::size_t first_part = (Capacity - start) < to_write ? (Capacity - start) : to_write;
        std::memcpy(buffer_ + start, data, first_part * sizeof(T));
        const std::size_t second_part = to_write - first_part;
        if (second_part > 0) std::memcpy(buffer_, data + first_part, second_part * sizeof(T));

        write_index_.store(write + to_write, std::memory_order_release);
        return to_write;
    }

    std::size_t pop(T* out, std::size_t count) noexcept {
        if (!out || count == 0) return 0;
        const std::size_t read = read_index_.load(std::memory_order_relaxed);
        const std::size_t write = write_index_.load(std::memory_order_acquire);
        const std::size_t available = write - read;
        const std::size_t to_read = count < available ? count : available;
        if (to_read == 0) return 0;

        const std::size_t start = read & kMask;
        const std::size_t first_part = (Capacity - start) < to_read ? (Capacity - start) : to_read;
        std::memcpy(out, buffer_ + start, first_part * sizeof(T));
        const std::size_t second_part = to_read - first_part;
        if (second_part > 0) std::memcpy(out + first_part, buffer_, second_part * sizeof(T));

        read_index_.store(read + to_read, std::memory_order_release);
        return to_read;
    }

private:
    static constexpr std::size_t kMask = Capacity - 1;
    alignas(64) std::atomic<std::size_t> write_index_{0};
    alignas(64) std::atomic<std::size_t> read_index_{0};
    T buffer_[Capacity]{};
};

}  // namespace musicpaglu::audio
